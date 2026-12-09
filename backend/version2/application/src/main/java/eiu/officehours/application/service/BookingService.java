package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookings;
    private final BookingParticipantRepository participants;
    private final BookingEventRepository events;
    private final BookingIdempotencyRepository idempotency;
    private final MeetingRecordRepository records;
    private final NotificationService notificationService;
    private final UserRepository users;
    private final SlotRepository slots;
    private final SemesterRepository semesters;
    private final SemesterService semesterService;
    private final ConflictService conflicts;
    private final BookingProperties properties;
    private final DataAccess jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final ZoneId institutionZone;

    @Getter
    @AllArgsConstructor
    private static class Identity {
        private UUID slotId;
        private UUID studentId;
        private UUID lecturerId;
    }

    @UnitOfWork
    public BookingResponse create(AccessIdentity jwt, BookingCreateRequest request, String key) {
        if (request.getParticipantEmails() != null && !request.getParticipantEmails().isEmpty())
            throw new AppException(BookingParticipantError.INVALID_GROUP_PARTICIPANTS);
        return createRequest(
                jwt,
                request.getSlotId(),
                request.getTopic(),
                List.of(),
                false,
                key,
                requestHash("CREATE", request));
    }

    @UnitOfWork
    public BookingResponse createGroup(
            AccessIdentity jwt, GroupBookingCreateRequest request, String key) {
        return createRequest(
                jwt,
                request.getSlotId(),
                request.getTopic(),
                request.getParticipantEmails(),
                true,
                key,
                requestHash("GROUP_CREATE", request));
    }

    private BookingResponse createRequest(
            AccessIdentity jwt,
            UUID slotId,
            String topic,
            List<String> emails,
            boolean group,
            String key,
            String hash) {
        BookingResponse replay = replay(jwt, key, hash, false);
        if (replay != null) return replay;
        UUID lecturerId = slotLecturer(slotId);
        Map<String, UUID> resolved = resolveEmails(emails, actorId(jwt));
        List<UUID> ids = new ArrayList<>(resolved.values());
        ids.add(actorId(jwt));
        ids.add(lecturerId);
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        requireRole(actor, UserRole.STUDENT);
        replay = replay(jwt, key, hash, true);
        if (replay != null) return replay;
        List<User> students = resolvedStudents(resolved, locked);
        students.add(0, actor);
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(slotId)).get(slotId);
        Semester semester = slotSemester(slot);
        if (group && (students.size() < 2 || slot.getCapacity() < students.size()))
            throw new AppException(BookingParticipantError.GROUP_CAPACITY_EXCEEDED);
        for (User student : students)
            if (bookings.hasActiveRequest(
                    student.getId(),
                    slotId,
                    List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)))
                throw new AppException(BookingError.DUPLICATE_BOOKING_REQUEST);
        validateTarget(slot, semester, students, null, false, clock.instant());
        Booking booking =
                bookings.saveAndFlush(
                        Booking.builder()
                                .slot(slot)
                                .student(actor)
                                .semester(semester)
                                .topic(text(topic))
                                .isGroup(group)
                                .createdAt(clock.instant())
                                .build());
        for (User student : students)
            if (!student.getId().equals(actor.getId()))
                participants.save(
                        BookingParticipant.builder()
                                .id(new BookingParticipantId(booking.getId(), student.getId()))
                                .booking(booking)
                                .student(student)
                                .joinedAt(clock.instant())
                                .build());
        participants.flush();
        event(booking, actor, "REQUESTED", null, group ? "Group request" : null, null);
        List<User> recipients = new ArrayList<>(students);
        recipients.add(slot.getLecturer());
        notify(booking, actor, "booking.pending", recipients);
        BookingResponse response = response(booking, participantResponses(List.of(booking)));
        remember(actor, key, hash, response);
        return response;
    }

    private Map<String, UUID> resolveEmails(List<String> emails, UUID owner) {
        Map<String, UUID> resolved = new LinkedHashMap<>();
        for (String email : emails) {
            String normalized = email.strip().toLowerCase(Locale.ROOT);
            if (resolved.containsKey(normalized))
                throw new AppException(BookingParticipantError.INVALID_GROUP_PARTICIPANTS);
            resolved.put(normalized, null);
        }
        if (resolved.isEmpty()) return resolved;
        jdbc.named()
                .query(
                        "BookingService.resolveEmails.1",
                        Map.of("emails", resolved.keySet()),
                        (DataAccess.Consumer)
                                row ->
                                        resolved.put(
                                                row.getString("email"),
                                                row.getObject("id", UUID.class)));
        List<String> unresolved = new ArrayList<>();
        for (Map.Entry<String, UUID> entry : resolved.entrySet()) {
            if (entry.getValue() == null) unresolved.add(entry.getKey());
            else if (entry.getValue().equals(owner))
                throw new AppException(BookingParticipantError.INVALID_GROUP_PARTICIPANTS);
        }
        if (!unresolved.isEmpty())
            throw new AppException(
                    BookingParticipantError.UNRESOLVED_PARTICIPANTS,
                    Map.of("unresolvedEmails", unresolved));
        return resolved;
    }

    private List<User> resolvedStudents(Map<String, UUID> resolved, Map<UUID, User> locked) {
        List<User> result = new ArrayList<>();
        List<String> invalid = new ArrayList<>();
        for (Map.Entry<String, UUID> entry : resolved.entrySet()) {
            User user = locked.get(entry.getValue());
            if (user == null
                    || !user.isActive()
                    || user.getRole() != UserRole.STUDENT
                    || !user.getEmail().equalsIgnoreCase(entry.getKey()))
                invalid.add(entry.getKey());
            else result.add(user);
        }
        if (!invalid.isEmpty())
            throw new AppException(
                    BookingParticipantError.UNRESOLVED_PARTICIPANTS,
                    Map.of("unresolvedEmails", invalid));
        return result;
    }

    @UnitOfWork
    public BookingResponse addParticipant(
            AccessIdentity jwt, UUID bookingId, BookingParticipantAddRequest request) {
        Identity identity = identity(bookingId);
        Map<String, UUID> resolved = resolveEmails(List.of(request.getEmail()), identity.studentId);
        List<UUID> ids = affectedUsers(jwt, bookingId, identity);
        ids.addAll(resolved.values());
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        requireRole(actor, UserRole.STUDENT);
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(bookingId)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        requireViewer(actor, booking);
        if (!booking.isGroup()) throw new AppException(BookingParticipantError.NOT_GROUP_BOOKING);
        List<User> current = students(booking, locked);
        User added = resolvedStudents(resolved, locked).get(0);
        for (User member : current)
            if (member.getId().equals(added.getId()))
                return response(booking, participantResponses(List.of(booking)));
        requireActiveState(booking);
        if (!slot.getStartAt().isAfter(clock.instant()))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        if (current.size() + 1 > slot.getCapacity())
            throw new AppException(BookingParticipantError.GROUP_CAPACITY_EXCEEDED);
        if (bookings.hasActiveRequest(
                added.getId(),
                slot.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)))
            throw new AppException(BookingError.DUPLICATE_BOOKING_REQUEST);
        current.add(added);
        for (User student : current) {
            if (!student.isActive() || student.getRole() != UserRole.STUDENT)
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
            ConflictService.Context context =
                    conflicts.prepare(
                            List.of(slot),
                            student,
                            booking.getSemester(),
                            slot.getStartAt(),
                            slot.getEndAt(),
                            clock.instant());
            // CẦN GIỮ: đã giữ lecturer/booking lock, loại đúng commitment của nhóm hiện tại.
            conflicts.ignoreExistingSlot(context, slot.getId());
            ConflictService.Assessment assessment =
                    conflicts.assessGroupChange(
                            slot, context, booking.getStatus() == BookingStatus.CONFIRMED);
            if (!assessment.isAvailable()) throw new AppException(SlotError.SLOT_UNAVAILABLE);
            if (assessment.isConflict())
                throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        }
        participants.saveAndFlush(
                BookingParticipant.builder()
                        .id(new BookingParticipantId(bookingId, added.getId()))
                        .booking(booking)
                        .student(added)
                        .joinedAt(clock.instant())
                        .build());
        event(
                booking,
                actor,
                "PARTICIPANT_ADDED",
                booking.getStatus(),
                "Added " + added.getEmail(),
                null);
        List<User> recipients = new ArrayList<>(current);
        recipients.add(slot.getLecturer());
        membershipNotice(booking, actor, recipients, "ADDED", added);
        return response(booking, participantResponses(List.of(booking)));
    }

    @UnitOfWork
    public void removeParticipant(AccessIdentity jwt, UUID bookingId, UUID memberId) {
        Identity identity = identity(bookingId);
        List<UUID> ids = affectedUsers(jwt, bookingId, identity);
        ids.add(memberId);
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        if (actor.getRole() != UserRole.ADMIN
                && !(actor.getRole() == UserRole.STUDENT && actor.getId().equals(memberId)))
            throw new AppException(AuthError.ACCESS_DENIED);
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(bookingId)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        if (!booking.isGroup()) throw new AppException(BookingParticipantError.NOT_GROUP_BOOKING);
        if (memberId.equals(booking.getStudent().getId()))
            throw new AppException(BookingParticipantError.GROUP_OWNER_CANNOT_LEAVE);
        BookingParticipantId key = new BookingParticipantId(bookingId, memberId);
        if (!participants.existsById(key)) return;
        requireActiveState(booking);
        if (!slot.getStartAt().isAfter(clock.instant()))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        students(booking, locked);
        User removed = locked.get(memberId);
        participants.deleteById(key);
        participants.flush();
        event(
                booking,
                actor,
                "PARTICIPANT_REMOVED",
                booking.getStatus(),
                "Removed " + removed.getEmail(),
                null);
        membershipNotice(booking, actor, parties(booking), "REMOVED", removed);
        if (!actor.getId().equals(memberId))
            notificationService.publish(
                    removed,
                    "booking.cancelled",
                    mapper.writeValueAsString(
                            Map.of(
                                    "bookingId",
                                    bookingId,
                                    "lecturerName",
                                    slot.getLecturer().getFullName(),
                                    "startAt",
                                    slot.getStartAt(),
                                    "membershipAction",
                                    "REMOVED",
                                    "affectedStudentId",
                                    memberId)),
                    null);
    }

    private void membershipNotice(
            Booking booking, User actor, List<User> recipients, String action, User member) {
        Set<UUID> sent = new HashSet<>();
        String type =
                booking.getStatus() == BookingStatus.CONFIRMED
                        ? "booking.confirmed"
                        : "booking.pending";
        for (User user : recipients)
            if (user.isActive() && !user.getId().equals(actor.getId()) && sent.add(user.getId()))
                notificationService.publish(
                        user,
                        type,
                        mapper.writeValueAsString(
                                Map.of(
                                        "bookingId",
                                        booking.getId(),
                                        "lecturerName",
                                        booking.getSlot().getLecturer().getFullName(),
                                        "startAt",
                                        booking.getSlot().getStartAt(),
                                        "membershipAction",
                                        action,
                                        "affectedStudentId",
                                        member.getId())),
                        null);
    }

    @UnitOfWork(readOnly = true)
    public PageResponse<BookingResponse> list(AccessIdentity jwt, BookingQuery query) {
        User actor = readActor(jwt);
        if (actor.getRole() != UserRole.ADMIN
                && (query.getLecturerId() != null || query.getStudentId() != null))
            throw new AppException(AuthError.ACCESS_DENIED);
        boolean dates = query.getFrom() != null || query.getTo() != null;
        Instant from = Instant.EPOCH, to = Instant.EPOCH;
        try {
            if (dates) {
                if (query.getFrom() == null
                        || query.getTo() == null
                        || query.getTo().isBefore(query.getFrom())
                        || ChronoUnit.DAYS.between(query.getFrom(), query.getTo()) >= 366)
                    throw new IllegalArgumentException();
                from = query.getFrom().atStartOfDay(institutionZone).toInstant();
                to = query.getTo().plusDays(1).atStartOfDay(institutionZone).toInstant();
            }
        } catch (DateTimeException | IllegalArgumentException exception) {
            throw new AppException(BookingError.INVALID_BOOKING_QUERY);
        }
        Page<Booking> page =
                bookings.searchBookings(
                        actor.getRole().name(),
                        actor.getId(),
                        query.getStatus() == null ? null : query.getStatus().name(),
                        query.getSemesterId(),
                        query.getLecturerId(),
                        query.getStudentId(),
                        dates,
                        from,
                        to,
                        keyword(query.getQ()),
                        PageRequest.of(
                                query.getPage(), query.getSize(), bookingSort(query.getSort())));
        Map<UUID, List<BookingParticipantResponse>> members =
                participantResponses(page.getContent());
        List<BookingResponse> result = new ArrayList<>();
        for (Booking booking : page) result.add(response(booking, members));
        return new PageResponse<>(
                result,
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize());
    }

    @UnitOfWork(readOnly = true)
    public BookingResponse detail(AccessIdentity jwt, UUID id) {
        Booking booking = readable(jwt, id);
        return response(booking, participantResponses(List.of(booking)));
    }

    @UnitOfWork(readOnly = true)
    public List<BookingTimelineResponse> timeline(AccessIdentity jwt, UUID id) {
        readable(jwt, id);
        List<BookingTimelineResponse> result = new ArrayList<>();
        for (BookingEvent event : events.findByBookingIdOrderBySequenceNoAsc(id))
            result.add(
                    new BookingTimelineResponse(
                            event.getId(),
                            event.getAction(),
                            event.getOccurredAt(),
                            event.getToStatus(),
                            event.getFromStatus(),
                            event.getActorId(),
                            event.getReason(),
                            event.getRelatedBookingId()));
        return result;
    }

    @UnitOfWork(readOnly = true)
    public BookingMeetingRecordResponse meetingRecord(AccessIdentity jwt, UUID id) {
        readable(jwt, id);
        return recordResponse(
                records.findByBookingId(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                MeetingRecordError.MEETING_RECORD_NOT_FOUND)));
    }

    @UnitOfWork
    public BookingResponse transition(
            AccessIdentity jwt, UUID id, String action, BookingReasonRequest request) {
        Identity identity = identity(id);
        Map<UUID, User> locked = lockUsers(jwt, affectedUsers(jwt, id, identity));
        User actor = locked.get(actorId(jwt));
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(id)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        requireViewer(actor, booking);
        String reason = text(request == null ? null : request.getReason());
        Instant now = clock.instant();
        BookingStatus before = booking.getStatus();
        if (action.equals("cancel")) {
            // Thành viên nhóm chỉ xem; không tự hủy cả cuộc hẹn của owner.
            if (actor.getRole() != UserRole.ADMIN
                    && !actor.getId().equals(booking.getStudent().getId())
                    && !actor.getId().equals(slot.getLecturer().getId()))
                throw new AppException(AuthError.ACCESS_DENIED);
            requireActiveState(booking);
            notice(slot, actor, reason, now);
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(now);
            booking.setCancelledBy(actor);
            bookings.saveAndFlush(booking);
            reopen(slot);
            event(booking, actor, "CANCELLED", before, reason, null);
            notify(booking, actor, "booking.cancelled", parties(booking));
        } else {
            requireLecturerOwner(actor, booking);
            if (action.equals("confirm")) {
                if (booking.getStatus() == BookingStatus.DECLINED
                        && (events.existsByBookingIdAndAction(id, "AUTO_DECLINED")
                                || bookings.existsBySlotIdAndStatus(
                                        slot.getId(), BookingStatus.CONFIRMED)))
                    throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
                requireStatus(booking, BookingStatus.PENDING);
                if (bookings.existsBySlotIdAndStatus(slot.getId(), BookingStatus.CONFIRMED))
                    throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
                List<User> students = students(booking, locked);
                validateTarget(slot, booking.getSemester(), students, slot.getId(), true, now);
                booking.setStatus(BookingStatus.CONFIRMED);
                booking.setConfirmedAt(now);
                bookings.saveAndFlush(booking);
                slot.setStatus(SlotStatus.FULL);
                List<Booking> competitors =
                        bookings.findPendingForUpdate(slot.getId(), BookingStatus.PENDING);
                event(booking, actor, "CONFIRMED", before, reason, null);
                notify(booking, actor, "booking.confirmed", students);
                // CẦN GIỮ: mọi P7 mutation giữ lecturer lock; các pending mới không thể chen vào.
                for (Booking loser : competitors) {
                    loser.setStatus(BookingStatus.DECLINED);
                    loser.setDeclineReason("Another request was confirmed for this slot.");
                    event(
                            loser,
                            actor,
                            "AUTO_DECLINED",
                            BookingStatus.PENDING,
                            loser.getDeclineReason(),
                            null);
                    notify(loser, actor, "booking.declined", parties(loser));
                }
            } else if (action.equals("decline")) {
                requireStatus(booking, BookingStatus.PENDING);
                booking.setStatus(BookingStatus.DECLINED);
                booking.setDeclineReason(reason);
                event(booking, actor, "DECLINED", before, reason, null);
                notify(booking, actor, "booking.declined", parties(booking));
            } else if (action.equals("complete") || action.equals("no-show")) {
                requireStatus(booking, BookingStatus.CONFIRMED);
                if (now.isBefore(slot.getEndAt()))
                    throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
                booking.setStatus(
                        action.equals("complete")
                                ? BookingStatus.COMPLETED
                                : BookingStatus.NO_SHOW);
                event(
                        booking,
                        actor,
                        action.equals("complete") ? "COMPLETED" : "NO_SHOW",
                        before,
                        reason,
                        null);
            } else throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        }
        return response(booking, participantResponses(List.of(booking)));
    }

    @UnitOfWork
    public BookingResponse reschedule(
            AccessIdentity jwt, UUID id, BookingRescheduleRequest request, String key) {
        String hash = requestHash("RESCHEDULE:" + id, request);
        BookingResponse replay = replay(jwt, key, hash, false);
        if (replay != null) return replay;
        Identity identity = identity(id);
        if (!slotLecturer(request.getNewSlotId()).equals(identity.lecturerId))
            throw new AppException(SlotError.SLOT_UNAVAILABLE);
        Map<UUID, User> locked = lockUsers(jwt, affectedUsers(jwt, id, identity));
        User actor = locked.get(actorId(jwt));
        requireRole(actor, UserRole.STUDENT);
        replay = replay(jwt, key, hash, true);
        if (replay != null) return replay;
        semesterService.lockForScheduling();
        Map<UUID, Slot> held = lockSlots(List.of(identity.slotId, request.getNewSlotId()));
        Booking old =
                bookings.findLockedById(id)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        if (!old.getStudent().getId().equals(actor.getId()))
            throw new AppException(BookingError.BOOKING_NOT_FOUND);
        requireActiveState(old);
        Slot target = held.get(request.getNewSlotId());
        if (target.getId().equals(old.getSlot().getId()))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        Instant now = clock.instant();
        notice(old.getSlot(), actor, null, now);
        notice(target, actor, null, now);
        List<User> students = students(old, locked);
        Semester semester = slotSemester(target);
        validateTarget(target, semester, students, old.getSlot().getId(), false, now);
        BookingStatus before = old.getStatus();
        old.setStatus(BookingStatus.CANCELLED);
        old.setCancelledAt(now);
        old.setCancelledBy(actor);
        // CẦN GIỮ: flush giải phóng confirmed exclusion trước khi tạo replacement.
        // Bất kỳ lỗi sau đây đều rollback cả cancel, audit, notification và idempotency.
        bookings.saveAndFlush(old);
        reopen(old.getSlot());
        Booking replacement =
                bookings.saveAndFlush(
                        Booking.builder()
                                .slot(target)
                                .student(old.getStudent())
                                .semester(semester)
                                .topic(old.getTopic())
                                .isGroup(old.isGroup())
                                .recurringBooking(old.getRecurringBooking())
                                .createdAt(now)
                                .build());
        for (User student : students)
            if (!student.getId().equals(old.getStudent().getId()))
                participants.save(
                        BookingParticipant.builder()
                                .id(new BookingParticipantId(replacement.getId(), student.getId()))
                                .booking(replacement)
                                .student(student)
                                .joinedAt(now)
                                .build());
        event(old, actor, "RESCHEDULED", before, null, replacement.getId());
        event(replacement, actor, "REQUESTED", null, null, old.getId());
        notify(old, actor, "booking.cancelled", parties(old));
        notify(replacement, actor, "booking.pending", List.of(target.getLecturer()));
        BookingResponse response =
                response(replacement, participantResponses(List.of(replacement)));
        remember(actor, key, hash, response);
        return response;
    }

    @UnitOfWork
    public BookingResponse updateMeetingUrl(
            AccessIdentity jwt, UUID id, BookingMeetingUrlRequest request) {
        Booking booking = lockForEdit(jwt, id);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        requireLecturerOwner(actor, booking);
        if (!request.isMeetingUrlPresent())
            throw new AppException(BookingError.INVALID_BOOKING_MEETING_URL);
        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.DECLINED)
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        String url = request.getMeetingUrl();
        if (url != null) {
            try {
                URI parsed = URI.create(url);
                if (!"https".equalsIgnoreCase(parsed.getScheme())
                        || parsed.getHost() == null
                        || parsed.getRawUserInfo() != null
                        || url.length() > 500) throw new IllegalArgumentException();
                url = "https" + url.substring(url.indexOf(':'));
            } catch (IllegalArgumentException exception) {
                throw new AppException(BookingError.INVALID_BOOKING_MEETING_URL);
            }
        }
        if (!Objects.equals(url, booking.getMeetingUrl())) {
            booking.setMeetingUrl(url);
            event(booking, actor, "LINK_UPDATED", booking.getStatus(), null, null);
        }
        return response(booking, participantResponses(List.of(booking)));
    }

    @UnitOfWork
    public BookingMeetingRecordResponse updateMeetingRecord(
            AccessIdentity jwt, UUID id, BookingMeetingRecordRequest request) {
        Booking booking = lockForEdit(jwt, id);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        requireLecturerOwner(actor, booking);
        if ((booking.getStatus() != BookingStatus.COMPLETED
                        && booking.getStatus() != BookingStatus.NO_SHOW)
                || clock.instant().isBefore(booking.getSlot().getEndAt()))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        if (request.getAttended() != (booking.getStatus() == BookingStatus.COMPLETED))
            throw new AppException(BookingError.BOOKING_ATTENDANCE_MISMATCH);
        MeetingRecord record = records.findByBookingId(id).orElse(null);
        String notes = text(request.getNotes());
        if (record == null
                || record.isAttended() != request.getAttended()
                || !Objects.equals(record.getNotes(), notes)) {
            if (record == null) record = MeetingRecord.builder().booking(booking).build();
            record.setAttended(request.getAttended());
            record.setNotes(notes);
            record.setRecordedAt(clock.instant());
            record = records.saveAndFlush(record);
            event(booking, actor, "RECORD_UPDATED", booking.getStatus(), null, null);
        }
        return recordResponse(record);
    }

    // CẦN GIỮ: chỉ WaitlistService đã giữ users/catalog/slot/offer locks và kiểm version gọi.
    // Không qua HTTP confirm của lecturer, không bỏ source/publication cho booking mới.
    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public BookingResponse acceptWaitlistOffer(WaitlistEntry offer, User student) {
        return confirmWaitlistOffer(offer, student, student, null);
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public BookingResponse assignWaitlistByAdmin(
            WaitlistEntry offer, User student, User admin, String reason) {
        if (admin.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
        return confirmWaitlistOffer(offer, student, admin, reason);
    }

    private BookingResponse confirmWaitlistOffer(
            WaitlistEntry offer, User student, User actor, String overrideReason) {
        Slot slot = offer.getSlot();
        Instant now = clock.instant();
        if (offer.getStatus() != WaitlistStatus.OFFERED
                || !offer.getStudent().getId().equals(student.getId())
                || offer.getOfferExpiresAt() == null
                || !offer.getOfferExpiresAt().isAfter(now))
            throw new AppException(WaitlistEntryError.INVALID_WAITLIST_TRANSITION);
        if (student.getRole() != UserRole.STUDENT || !student.isActive())
            throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
        List<Booking> pending = bookings.findPendingForUpdate(slot.getId(), BookingStatus.PENDING);
        // CẦN GIỮ: khóa tất cả pending trước notification; lỗi eligibility phía sau rollback cả
        // thay đổi này.
        if (overrideReason != null)
            for (Booking old : pending)
                if (old.getStudent().getId().equals(student.getId())) {
                    if (old.isGroup() || !participants.findStudentIds(old.getId()).isEmpty())
                        throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
                    old.setStatus(BookingStatus.DECLINED);
                    old.setDeclineReason(overrideReason);
                    event(
                            old,
                            actor,
                            "AUTO_DECLINED",
                            BookingStatus.PENDING,
                            old.getDeclineReason(),
                            null);
                }
        bookings.flush();
        Semester semester = slotSemester(slot);
        ConflictService.Context context =
                conflicts.prepare(
                        List.of(slot), student, semester, slot.getStartAt(), slot.getEndAt(), now);
        conflicts.ignoreHeldSlotForAcceptance(context, slot.getId());
        ConflictService.Assessment assessment = conflicts.assess(slot, context);
        if (!assessment.isAvailable()) throw new AppException(SlotError.SLOT_UNAVAILABLE);
        if (assessment.isConflict()) throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        Booking booking =
                bookings.saveAndFlush(
                        Booking.builder()
                                .slot(slot)
                                .student(student)
                                .semester(semester)
                                .status(BookingStatus.CONFIRMED)
                                .createdAt(now)
                                .confirmedAt(now)
                                .build());
        slot.setStatus(SlotStatus.FULL);
        List<Booking> competitors = pending;
        event(
                booking,
                actor,
                "CONFIRMED",
                null,
                overrideReason == null
                        ? "Accepted a waitlist offer"
                        : "Administrator reassignment: " + overrideReason,
                null);
        for (Booking loser : competitors) {
            if (loser.getStatus() != BookingStatus.PENDING) continue;
            loser.setStatus(BookingStatus.DECLINED);
            loser.setDeclineReason("A waitlist offer was accepted for this slot.");
            event(
                    loser,
                    actor,
                    "AUTO_DECLINED",
                    BookingStatus.PENDING,
                    loser.getDeclineReason(),
                    null);
        }
        // Tất cả business row locks đã giữ trước publish; sau đây chỉ ghi audit/outbox.
        String payload =
                mapper.writeValueAsString(
                        Map.of(
                                "administratorReassignment",
                                overrideReason != null,
                                "bookingId",
                                booking.getId(),
                                "lecturerName",
                                slot.getLecturer().getFullName(),
                                "startAt",
                                slot.getStartAt()));
        notificationService.publish(student, "booking.confirmed", payload, null);
        if (overrideReason == null)
            notify(booking, student, "booking.confirmed", List.of(slot.getLecturer()));
        else notificationService.publish(slot.getLecturer(), "booking.confirmed", payload, null);
        for (Booking loser : competitors) notify(loser, actor, "booking.declined", parties(loser));
        return response(booking, Map.of());
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public void createRecurringOccurrences(
            RecurringBooking parent, User actor, List<Slot> selected) {
        List<Booking> created = new ArrayList<>();
        for (Slot slot : selected) {
            Booking booking =
                    bookings.saveAndFlush(
                            Booking.builder()
                                    .slot(slot)
                                    .student(actor)
                                    .semester(parent.getSemester())
                                    .recurringBooking(parent)
                                    .createdAt(clock.instant())
                                    .build());
            event(booking, actor, "REQUESTED", null, "Recurring series " + parent.getId(), null);
            created.add(booking);
        }
        // CẦN GIỮ: mọi occurrence đã tạo/khóa trước publish; không gọi create() nhiều lần trong
        // loop.
        for (Booking booking : created)
            notify(booking, actor, "booking.pending", List.of(parent.getLecturer()));
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public void cancelRecurringOccurrences(User actor, List<Booking> rows, String reason) {
        Instant now = clock.instant();
        for (Booking booking : rows) notice(booking.getSlot(), actor, reason, now);
        for (Booking booking : rows) {
            BookingStatus before = booking.getStatus();
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(now);
            booking.setCancelledBy(actor);
            bookings.saveAndFlush(booking);
            reopen(booking.getSlot());
            event(
                    booking,
                    actor,
                    "CANCELLED",
                    before,
                    "Recurring series cancelled" + (reason == null ? "" : ": " + reason),
                    null);
        }
        for (Booking booking : rows) notify(booking, actor, "booking.cancelled", parties(booking));
    }

    private Booking lockForEdit(AccessIdentity jwt, UUID id) {
        Identity identity = identity(id);
        lockUsers(jwt, affectedUsers(jwt, id, identity));
        semesterService.lockForScheduling();
        lockSlots(List.of(identity.slotId));
        return bookings.findLockedById(id)
                .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
    }

    private Identity identity(UUID id) {
        List<Identity> result =
                jdbc.query(
                        "BookingService.identity.1",
                        (row, index) ->
                                new Identity(
                                        row.getObject(1, UUID.class),
                                        row.getObject(2, UUID.class),
                                        row.getObject(3, UUID.class)),
                        id);
        if (result.isEmpty()) throw new AppException(BookingError.BOOKING_NOT_FOUND);
        return result.get(0);
    }

    private UUID slotLecturer(UUID id) {
        List<UUID> result =
                jdbc.query(
                        "BookingService.slotLecturer.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        id);
        if (result.isEmpty()) throw new AppException(SlotError.SLOT_NOT_FOUND);
        return result.get(0);
    }

    private List<UUID> affectedUsers(AccessIdentity jwt, UUID bookingId, Identity identity) {
        List<UUID> ids =
                new ArrayList<>(List.of(actorId(jwt), identity.studentId, identity.lecturerId));
        ids.addAll(participants.findStudentIds(bookingId));
        return ids;
    }

    private Map<UUID, User> lockUsers(AccessIdentity jwt, Collection<UUID> ids) {
        if ("ADMIN".equals(jwt.getClaimAsString("role")))
            jdbc.execute("BookingService.lockUsers.1");
        List<UUID> sorted = new ArrayList<>(new HashSet<>(ids));
        sorted.sort(Comparator.comparing(UUID::toString));
        Map<UUID, User> result = new HashMap<>();
        for (UUID id : sorted) {
            // CẦN GIỮ: NO KEY UPDATE vẫn serialize với P3/P4/P5 FOR UPDATE,
            // nhưng cho FK KEY SHARE của notification tới đối thủ đã auto-decline.
            // FOR UPDATE ở đây có thể khóa chéo với student đang chờ lecturer lock.
            List<UUID> found =
                    jdbc.query(
                            "BookingService.lockUsers.2",
                            (row, index) -> row.getObject(1, UUID.class),
                            id);
            if (found.isEmpty()) throw new AppException(UserError.USER_NOT_FOUND);
            result.put(id, users.findById(id).orElseThrow());
        }
        if (!AccountIdentity.matches(result.get(actorId(jwt)), jwt))
            throw new AppException(AuthError.UNAUTHENTICATED);
        return result;
    }

    private Map<UUID, Slot> lockSlots(Collection<UUID> ids) {
        List<UUID> unique = new ArrayList<>(new HashSet<>(ids));
        // Scalar trước khi lock không đưa Slot chưa khóa vào persistence context.
        List<UUID> sorted =
                jdbc.named()
                        .query(
                                "BookingService.lockSlots.1",
                                Map.of("ids", unique),
                                (row, index) -> row.getObject(1, UUID.class));
        if (sorted.size() != unique.size()) throw new AppException(SlotError.SLOT_NOT_FOUND);
        Map<UUID, Slot> held = new HashMap<>();
        for (UUID id : sorted)
            held.put(
                    id,
                    slots.findLockedById(id)
                            .orElseThrow(() -> new AppException(SlotError.SLOT_NOT_FOUND)));
        return held;
    }

    private Semester slotSemester(Slot slot) {
        if (slot.getRule() != null) return slot.getRule().getSemester();
        LocalDate from = slot.getStartAt().atZone(institutionZone).toLocalDate();
        LocalDate to = slot.getEndAt().minusNanos(1).atZone(institutionZone).toLocalDate();
        List<Semester> candidates =
                semesters
                        .findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                                from, to);
        if (candidates.isEmpty()) throw new AppException(SemesterError.SEMESTER_NOT_FOUND);
        return candidates.get(0);
    }

    private void validateTarget(
            Slot slot,
            Semester semester,
            List<User> students,
            UUID ignoredSlotId,
            boolean existing,
            Instant now) {
        if (students.size() > slot.getCapacity())
            throw new AppException(SlotError.SLOT_UNAVAILABLE);
        for (User student : students) {
            if (!student.isActive() || student.getRole() != UserRole.STUDENT)
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
            ConflictService.Context context =
                    conflicts.prepare(
                            List.of(slot),
                            student,
                            semester,
                            slot.getStartAt(),
                            slot.getEndAt(),
                            now);
            if (ignoredSlotId != null) conflicts.ignoreExistingSlot(context, ignoredSlotId);
            ConflictService.Assessment assessment =
                    existing
                            ? conflicts.assessExistingBooking(slot, context)
                            : conflicts.assess(slot, context);
            if (!assessment.isAvailable())
                throw new AppException(
                        SlotError.SLOT_UNAVAILABLE,
                        Map.of("waitlistAvailable", conflicts.canJoinWaitlist(slot, context)));
            if (assessment.isConflict())
                throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        }
    }

    private List<User> students(Booking booking, Map<UUID, User> locked) {
        Set<UUID> ids = new LinkedHashSet<>();
        ids.add(booking.getStudent().getId());
        ids.addAll(participants.findStudentIds(booking.getId()));
        List<User> result = new ArrayList<>();
        for (UUID id : ids) {
            // P11 có thể thêm member giữa scalar discovery và lock: trả409, không lock ngược thứ
            // tự.
            if (!locked.containsKey(id))
                throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
            result.add(locked.get(id));
        }
        return result;
    }

    private void notice(Slot slot, User actor, String reason, Instant now) {
        if (!slot.getStartAt().isAfter(now))
            throw new AppException(BookingError.BOOKING_NOTICE_PERIOD);
        if (Duration.between(now, slot.getStartAt()).compareTo(properties.getNoticePeriod()) < 0) {
            if (actor.getRole() != UserRole.ADMIN || reason == null)
                throw new AppException(
                        BookingError.BOOKING_NOTICE_PERIOD,
                        Map.of(
                                "noticePeriod",
                                properties.getNoticePeriod().toString(),
                                "adminReasonRequired",
                                actor.getRole() == UserRole.ADMIN));
        }
    }

    private void reopen(Slot slot) {
        if (slot.getStatus() == SlotStatus.FULL
                && !bookings.existsBySlotIdAndStatus(slot.getId(), BookingStatus.CONFIRMED))
            slot.setStatus(SlotStatus.OPEN);
    }

    private void requireActiveState(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.CONFIRMED)
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
    }

    private void requireStatus(Booking booking, BookingStatus status) {
        if (booking.getStatus() != status)
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
    }

    private void requireLecturerOwner(User actor, Booking booking) {
        requireRole(actor, UserRole.LECTURER);
        if (!actor.getId().equals(booking.getSlot().getLecturer().getId()))
            throw new AppException(BookingError.BOOKING_NOT_FOUND);
    }

    private void requireRole(User actor, UserRole role) {
        if (actor.getRole() != role) throw new AppException(AuthError.ACCESS_DENIED);
    }

    private void requireViewer(User actor, Booking booking) {
        if (actor.getRole() == UserRole.ADMIN
                || actor.getId().equals(booking.getStudent().getId())
                || actor.getId().equals(booking.getSlot().getLecturer().getId())
                || participants.existsByBookingIdAndStudentId(booking.getId(), actor.getId()))
            return;
        throw new AppException(BookingError.BOOKING_NOT_FOUND);
    }

    private Booking readable(AccessIdentity jwt, UUID id) {
        User actor = readActor(jwt);
        Booking booking =
                bookings.findDetailById(id)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        requireViewer(actor, booking);
        return booking;
    }

    private User readActor(AccessIdentity jwt) {
        User user =
                users.findById(actorId(jwt))
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(user, jwt)) throw new AppException(AuthError.UNAUTHENTICATED);
        return user;
    }

    private UUID actorId(AccessIdentity jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private void event(
            Booking booking,
            User actor,
            String action,
            BookingStatus before,
            String reason,
            UUID related) {
        events.save(
                BookingEvent.builder()
                        .booking(booking)
                        .actorId(actor.getId())
                        .action(action)
                        .fromStatus(before)
                        .toStatus(booking.getStatus())
                        .reason(reason)
                        .relatedBookingId(related)
                        .occurredAt(clock.instant())
                        .build());
    }

    private List<User> parties(Booking booking) {
        List<User> result =
                new ArrayList<>(List.of(booking.getSlot().getLecturer(), booking.getStudent()));
        for (BookingParticipant member :
                participants.findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(
                        List.of(booking.getId()))) result.add(member.getStudent());
        return result;
    }

    private void notify(Booking booking, User actor, String type, List<User> recipients) {
        Set<UUID> sent = new HashSet<>();
        for (User user : recipients)
            if (!user.getId().equals(actor.getId()) && user.isActive() && sent.add(user.getId()))
                notificationService.publish(
                        user,
                        type,
                        mapper.writeValueAsString(
                                Map.of(
                                        "bookingId",
                                        booking.getId(),
                                        "groupBooking",
                                        booking.isGroup(),
                                        "recipientIsLecturer",
                                        user.getId()
                                                .equals(booking.getSlot().getLecturer().getId()),
                                        "status",
                                        booking.getStatus().name(),
                                        "lecturerName",
                                        booking.getSlot().getLecturer().getFullName(),
                                        "startAt",
                                        booking.getSlot().getStartAt())),
                        null);
    }

    private BookingResponse response(
            Booking booking, Map<UUID, List<BookingParticipantResponse>> members) {
        Slot slot = booking.getSlot();
        boolean committed =
                booking.getStatus() == BookingStatus.CONFIRMED
                        || booking.getStatus() == BookingStatus.COMPLETED
                        || booking.getStatus() == BookingStatus.NO_SHOW;
        String link =
                committed
                        ? (booking.getMeetingUrl() == null
                                ? slot.getMeetingUrl()
                                : booking.getMeetingUrl())
                        : null;
        return new BookingResponse(
                booking.getId(),
                slot.getId(),
                slot.getLecturer().getId(),
                booking.getStudent().getId(),
                booking.getSemester().getId(),
                slot.getLecturer().getFullName(),
                booking.getStudent().getFullName(),
                slot.getLecturer().getDepartment(),
                booking.getTopic(),
                slot.getStartAt(),
                slot.getEndAt(),
                booking.getStatus(),
                link,
                members.getOrDefault(booking.getId(), List.of()),
                booking.getDeclineReason(),
                booking.getCreatedAt(),
                booking.getConfirmedAt(),
                booking.getCancelledAt(),
                booking.isGroup(),
                booking.getRecurringBooking() == null
                        ? null
                        : booking.getRecurringBooking().getId());
    }

    private Map<UUID, List<BookingParticipantResponse>> participantResponses(List<Booking> values) {
        if (values.isEmpty()) return Map.of();
        List<UUID> ids = new ArrayList<>();
        Map<UUID, UUID> owners = new HashMap<>();
        for (Booking booking : values) {
            ids.add(booking.getId());
            owners.put(booking.getId(), booking.getStudent().getId());
        }
        Map<UUID, List<BookingParticipantResponse>> result = new HashMap<>();
        for (BookingParticipant member :
                participants.findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(ids)) {
            UUID bookingId = member.getId().getBookingId();
            User student = member.getStudent();
            if (student.getId().equals(owners.get(bookingId))) continue;
            result.computeIfAbsent(bookingId, ignored -> new ArrayList<>())
                    .add(
                            new BookingParticipantResponse(
                                    student.getId(), student.getFullName(), student.getEmail()));
        }
        return result;
    }

    private BookingMeetingRecordResponse recordResponse(MeetingRecord record) {
        return new BookingMeetingRecordResponse(
                record.getId(),
                record.getBooking().getId(),
                record.isAttended(),
                record.getNotes(),
                record.getRecordedAt());
    }

    private String requestHash(String operation, Object body) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(
                                            (operation + "\n" + mapper.writeValueAsString(body))
                                                    .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private BookingResponse replay(
            AccessIdentity jwt, String key, String hash, boolean alreadyLocked) {
        if (key == null) return null;
        if (!key.matches("[\\x21-\\x7E]{1,128}"))
            throw new AppException(BookingError.INVALID_IDEMPOTENCY_KEY);
        BookingIdempotency existing =
                idempotency.findByActorIdAndIdempotencyKey(actorId(jwt), key).orElse(null);
        if (existing == null) return null;
        if (!alreadyLocked) lockUsers(jwt, List.of(actorId(jwt)));
        if (!hash.equals(existing.getRequestHash()))
            throw new AppException(BookingError.IDEMPOTENCY_KEY_REUSED);
        return mapper.readValue(existing.getResponseBody(), BookingResponse.class);
    }

    private void remember(User actor, String key, String hash, BookingResponse response) {
        if (key != null)
            idempotency.save(
                    BookingIdempotency.builder()
                            .actorId(actor.getId())
                            .idempotencyKey(key)
                            .requestHash(hash)
                            .responseBody(mapper.writeValueAsString(response))
                            .createdAt(clock.instant())
                            .build());
    }

    private Sort bookingSort(String value) {
        String[] parts = value == null ? new String[] {"startAt", "asc"} : value.split(",", -1);
        if (parts.length > 2
                || !Set.of("startAt", "endAt", "createdAt", "id").contains(parts[0])
                || (parts.length == 2 && !Set.of("asc", "desc").contains(parts[1])))
            throw new AppException(BookingError.INVALID_BOOKING_QUERY);
        String field =
                parts[0].equals("startAt") || parts[0].equals("endAt")
                        ? "slot." + parts[0]
                        : parts[0];
        Sort sort =
                Sort.by(
                        parts.length == 2 && parts[1].equals("desc")
                                ? Sort.Direction.DESC
                                : Sort.Direction.ASC,
                        field);
        return field.equals("id") ? sort : sort.and(Sort.by("id"));
    }

    private String text(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String keyword(String value) {
        String cleaned = text(value);
        return cleaned == null
                ? null
                : "%"
                        + cleaned.toLowerCase(Locale.ROOT)
                                .replace("\\", "\\\\")
                                .replace("%", "\\%")
                                .replace("_", "\\_")
                        + "%";
    }
}
