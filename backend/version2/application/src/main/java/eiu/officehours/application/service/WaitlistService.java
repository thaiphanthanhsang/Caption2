package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.WaitlistOfferRequest;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import tools.jackson.databind.ObjectMapper;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RequiredArgsConstructor
public class WaitlistService {
    private final WaitlistEntryRepository entries;
    private final WaitlistEventRepository events;
    private final UserRepository users;
    private final SlotRepository slots;
    private final SemesterService semesters;
    private final BookingRepository bookings;
    private final BookingService bookingService;
    private final ConflictService conflicts;
    private final NotificationService notifications;
    private final WaitlistProperties properties;
    private final DataAccess jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final ZoneId institutionZone;
    private final AllocationPolicyService allocationPolicies;
    private final AllocationAuditService allocationAudit;
    private final AllocationEngine allocationEngine;
    private final java.security.SecureRandom allocationRandom = new java.security.SecureRandom();
    private static final List<WaitlistStatus> ACTIVE =
            List.of(WaitlistStatus.WAITING, WaitlistStatus.OFFERED);

    @AllArgsConstructor
    private static class Identity {
        UUID slotId;
        UUID studentId;
        UUID lecturerId;
    }

    @UnitOfWork
    public WaitlistResponse join(AccessIdentity jwt, UUID slotId) {
        UUID lecturerId = slotLecturer(slotId);
        Map<UUID, User> locked = lockUsers(jwt, List.of(actorId(jwt), lecturerId));
        User actor = locked.get(actorId(jwt));
        requireStudent(actor);
        semesters.lockForScheduling();
        Slot slot = lockSlot(slotId);
        WaitlistEntry entry = entries.findBySlotIdAndStudentId(slotId, actor.getId()).orElse(null);
        if (entry != null && ACTIVE.contains(entry.getStatus()))
            throw new AppException(WaitlistEntryError.ALREADY_WAITLISTED);
        if (entry != null && entry.getStatus() == WaitlistStatus.FULFILLED)
            throw new AppException(WaitlistEntryError.INVALID_WAITLIST_TRANSITION);
        if (bookings.hasActiveRequest(
                actor.getId(), slotId, List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)))
            throw new AppException(BookingError.DUPLICATE_BOOKING_REQUEST);
        Semester semester = semesters.resolveForSlot(slot);
        Instant now = clock.instant();
        ConflictService.Context context =
                conflicts.prepare(
                        List.of(slot), actor, semester, slot.getStartAt(), slot.getEndAt(), now);
        ConflictService.Assessment assessment = conflicts.assessForWaitlist(slot, context);
        if (!assessment.isAvailable()) throw new AppException(SlotError.SLOT_UNAVAILABLE);
        if (assessment.isConflict()) throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        if (!conflicts.canJoinWaitlist(slot, context))
            throw new AppException(WaitlistEntryError.WAITLIST_SLOT_NOT_CONTENDED);
        long count = jdbc.queryForObject("WaitlistService.join.1", Long.class, slotId);
        if (count >= properties.getMaxActivePerSlot())
            throw new AppException(WaitlistEntryError.WAITLIST_QUEUE_LIMIT);
        WaitlistStatus before = entry == null ? null : entry.getStatus();
        if (entry == null) entry = WaitlistEntry.builder().slot(slot).student(actor).build();
        entry.setStatus(WaitlistStatus.WAITING);
        entry.setRequestedAt(now);
        entry.setPriorityScore(null);
        entry.setOfferedAt(null);
        entry.setOfferExpiresAt(null);
        entry.setFulfilledBookingId(null);
        // CẦN GIỮ: không reset offerVersion khi rejoin cùng UUID.
        slot.setWaitlistCheckedAt(null);
        entry = entries.saveAndFlush(entry);
        audit(entry, actor, "JOINED", before, null, null);
        return response(entry, positions(List.of(slotId)), now);
    }

    @UnitOfWork(readOnly = true)
    public List<WaitlistResponse> mine(AccessIdentity jwt) {
        User actor = readActor(jwt);
        requireStudent(actor);
        List<WaitlistEntry> rows =
                entries.findByStudentIdOrderByRequestedAtDescIdAsc(actor.getId());
        List<UUID> waiting = new ArrayList<>();
        for (WaitlistEntry row : rows)
            if (row.getStatus() == WaitlistStatus.WAITING) waiting.add(row.getSlot().getId());
        Map<UUID, Integer> positions = positions(waiting);
        List<WaitlistResponse> result = new ArrayList<>();
        for (WaitlistEntry row : rows) result.add(response(row, positions, clock.instant()));
        return result;
    }

    @UnitOfWork(readOnly = true)
    public List<WaitlistQueueResponse> queue(AccessIdentity jwt, UUID slotId) {
        User actor = readActor(jwt);
        requireInstructor(actor, slotLecturer(slotId));
        return queueResponses(visible(List.of(slotId)), clock.instant());
    }

    @UnitOfWork(readOnly = true)
    public List<SlotWaitlistResponse> aggregate(
            AccessIdentity jwt, UUID lecturerId, UUID semesterId, LocalDate from, LocalDate to) {
        User actor = readActor(jwt);
        if (lecturerId == null) lecturerId = actor.getId();
        requireInstructor(actor, lecturerId);
        List<User> target = users.findAllById(List.of(lecturerId));
        if (target.isEmpty() || target.get(0).getRole() != UserRole.LECTURER)
            throw new AppException(UserError.USER_NOT_FOUND);
        LocalDate today = clock.instant().atZone(institutionZone).toLocalDate();
        if (from == null && to == null) {
            from = today;
            to = today.plusDays(13);
        }
        if (from == null
                || to == null
                || to.equals(LocalDate.MAX)
                || to.isBefore(from)
                || ChronoUnit.DAYS.between(from, to) >= 31)
            throw new AppException(WaitlistEntryError.INVALID_WAITLIST_RANGE);
        if (semesterId != null) {
            Semester semester = semesters.resolveSemester(semesterId);
            if (from.isBefore(semester.getStartDate())) from = semester.getStartDate();
            if (to.isAfter(semester.getEndDate())) to = semester.getEndDate();
        }
        if (to.isBefore(from)) return List.of();
        List<UUID> ids =
                jdbc.query(
                        "WaitlistService.aggregate.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        lecturerId,
                        clock.instant(),
                        from.atStartOfDay(institutionZone).toInstant(),
                        to.plusDays(1).atStartOfDay(institutionZone).toInstant(),
                        semesterId,
                        semesterId);
        if (ids.size() > 1000) throw new AppException(WaitlistEntryError.WAITLIST_QUERY_LIMIT);
        List<WaitlistEntry> active = visible(ids);
        Map<UUID, List<WaitlistEntry>> grouped = new HashMap<>();
        Map<UUID, Slot> definitions = new HashMap<>();
        for (WaitlistEntry row : active) {
            grouped.computeIfAbsent(row.getSlot().getId(), ignored -> new ArrayList<>()).add(row);
            definitions.put(row.getSlot().getId(), row.getSlot());
        }
        List<SlotWaitlistResponse> result = new ArrayList<>();
        for (UUID id : ids)
            if (grouped.containsKey(id)) {
                Slot slot = definitions.get(id);
                result.add(
                        new SlotWaitlistResponse(
                                id,
                                slot.getLecturer().getFullName(),
                                slot.getLecturer().getDepartment(),
                                slot.getStartAt(),
                                slot.getEndAt(),
                                queueResponses(grouped.get(id), clock.instant()),
                                "ACTIVE_POLICY"));
            }
        return result;
    }

    @UnitOfWork
    public void leave(AccessIdentity jwt, UUID id) {
        WaitlistEntry entry = lockOwned(jwt, id);
        if (!ACTIVE.contains(entry.getStatus())) return;
        WaitlistStatus before = entry.getStatus();
        entry.setStatus(WaitlistStatus.CANCELLED);
        entries.saveAndFlush(entry);
        audit(entry, users.findById(actorId(jwt)).orElseThrow(), "LEFT", before, null, null);
    }

    // CẦN GIỮ: trả lỗi 409 vẫn phải COMMIT trạng thái EXPIRED và thông báo hết hạn.
    @UnitOfWork(noRollbackFor = WaitlistOfferExpiredException.class)
    public WaitlistResponse decline(AccessIdentity jwt, UUID id, WaitlistOfferRequest request) {
        WaitlistEntry entry = lockOwned(jwt, id);
        version(entry, request);
        if (entry.getStatus() == WaitlistStatus.EXPIRED) throw new WaitlistOfferExpiredException();
        if (entry.getStatus() == WaitlistStatus.CANCELLED)
            return response(entry, Map.of(), clock.instant());
        requireOffered(entry);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        if (expired(entry, clock.instant())) {
            expire(entry, actor);
            throw new WaitlistOfferExpiredException();
        }
        entry.setStatus(WaitlistStatus.CANCELLED);
        entries.saveAndFlush(entry);
        audit(entry, actor, "DECLINED", WaitlistStatus.OFFERED, null, null);
        return response(entry, Map.of(), clock.instant());
    }

    // CẦN GIỮ: giống decline; các lỗi khác vẫn rollback toàn bộ booking/offer/outbox.
    @UnitOfWork(noRollbackFor = WaitlistOfferExpiredException.class)
    public BookingResponse accept(AccessIdentity jwt, UUID id, WaitlistOfferRequest request) {
        WaitlistEntry entry = lockOwned(jwt, id);
        version(entry, request);
        if (entry.getStatus() == WaitlistStatus.FULFILLED && entry.getFulfilledBookingId() != null)
            return bookingService.detail(jwt, entry.getFulfilledBookingId());
        if (entry.getStatus() == WaitlistStatus.EXPIRED) throw new WaitlistOfferExpiredException();
        requireOffered(entry);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        if (expired(entry, clock.instant())) {
            expire(entry, actor);
            throw new WaitlistOfferExpiredException();
        }
        BookingResponse booking = bookingService.acceptWaitlistOffer(entry, actor);
        entry.setStatus(WaitlistStatus.FULFILLED);
        entry.setFulfilledBookingId(booking.getId());
        entries.saveAndFlush(entry);
        audit(entry, actor, "ACCEPTED", WaitlistStatus.OFFERED, null, booking.getId());
        return booking;
    }

    @Getter
    @AllArgsConstructor
    private static class IssuedOffer {
        WaitlistQueueResponse offer;
        UUID runId;
    }

    @UnitOfWork
    public WaitlistQueueResponse offerNext(AccessIdentity jwt, UUID slotId) {
        return issue(jwt, slotId, "INSTRUCTOR_MANUAL", null).offer;
    }

    @UnitOfWork
    public void offerNextSystem(UUID slotId) {
        issue(null, slotId, "SYSTEM", null);
    }

    @UnitOfWork
    public AllocationRunResponse runAllocation(AccessIdentity jwt, UUID slotId, Integer seed) {
        IssuedOffer issued = issue(jwt, slotId, "ADMIN_MANUAL", seed);
        if (issued.runId == null)
            throw new AppException(AllocationPolicyError.ALLOCATION_REPLAY_UNSUPPORTED);
        return allocationAudit.run(issued.runId);
    }

    private IssuedOffer issue(
            AccessIdentity jwt, UUID slotId, String trigger, Integer suppliedSeed) {
        UUID lecturerId = slotLecturer(slotId);
        List<UUID> candidates =
                jdbc.query(
                        "WaitlistService.issue.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        slotId,
                        properties.getMaxActivePerSlot() + 2);
        if (candidates.size() > properties.getMaxActivePerSlot() + 1)
            throw new AppException(WaitlistEntryError.WAITLIST_QUEUE_LIMIT);
        List<UUID> ids = new ArrayList<>(candidates);
        ids.add(lecturerId);
        if (jwt != null) ids.add(actorId(jwt));
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = jwt == null ? null : locked.get(actorId(jwt));
        if (actor != null) requireInstructor(actor, lecturerId);
        if (trigger.equals("ADMIN_MANUAL") && (actor == null || actor.getRole() != UserRole.ADMIN))
            throw new AppException(AuthError.ACCESS_DENIED);
        AllocationPolicy policy = allocationPolicies.lockActive();
        semesters.lockForScheduling();
        Slot slot = lockSlot(slotId);
        List<WaitlistEntry> queue =
                entries.findDispatchQueueForUpdate(
                        slotId, WaitlistStatus.WAITING, WaitlistStatus.OFFERED);
        for (WaitlistEntry row : queue)
            if (!locked.containsKey(row.getStudent().getId()))
                throw new AppException(WaitlistEntryError.WAITLIST_CHANGED);
        // CẦN GIỮ: PostgreSQL làm tròn tới microseconds; chuẩn hóa trước khi tính để replay không
        // lệch 1ms.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        slot.setWaitlistCheckedAt(now);
        List<WaitlistEntry> expired = new ArrayList<>();
        for (WaitlistEntry row : queue)
            if (row.getStatus() == WaitlistStatus.OFFERED) {
                if (!expired(row, now)) {
                    slot.setWaitlistCheckedAt(null);
                    return new IssuedOffer(
                            queueResponse(row, null, now),
                            allocationAudit.offerRun(row.getId(), row.getOfferVersion()));
                }
                markExpired(row, actor);
                expired.add(row);
            }
        if (slot.getStatus() != SlotStatus.OPEN
                || !slot.isPublished()
                || !slot.getStartAt().isAfter(now)) {
            if (trigger.equals("ADMIN_MANUAL"))
                throw new AppException(AllocationPolicyError.SLOT_NOT_FREE);
            publishExpired(expired);
            return new IssuedOffer(null, null);
        }
        Semester semester;
        try {
            semester = semesters.resolveForSlot(slot);
        } catch (AppException exception) {
            if (trigger.equals("ADMIN_MANUAL")) throw exception;
            publishExpired(expired);
            return new IssuedOffer(null, null);
        }
        List<User> students = new ArrayList<>();
        for (WaitlistEntry row : queue)
            if (row.getStatus() == WaitlistStatus.WAITING) {
                User user = locked.get(row.getStudent().getId());
                if (user.isActive() && user.getRole() == UserRole.STUDENT) students.add(user);
            }
        Map<UUID, ConflictService.Context> contexts =
                conflicts.prepareForStudents(
                        List.of(slot), students, semester, slot.getStartAt(), slot.getEndAt(), now);
        List<AllocationCandidateInput> inputs =
                allocationAudit.inputs(queue, contexts, conflicts, policy, slot, now);
        int seed = suppliedSeed == null ? allocationRandom.nextInt() : suppliedSeed;
        List<AllocationCandidateScore> scores =
                allocationEngine.evaluate(
                        policy.getName(), mapper.readTree(policy.getConfig()), seed, now, inputs);
        UUID winner = allocationEngine.winner(scores);
        WaitlistEntry selected = null;
        for (WaitlistEntry row : queue) if (row.getId().equals(winner)) selected = row;
        Long version = selected == null ? null : Math.addExact(selected.getOfferVersion(), 1);
        UUID run =
                allocationAudit.record(
                        slot, actor, trigger, policy, seed, now, inputs, scores, queue, version);
        if (selected != null) {
            slot.setWaitlistCheckedAt(null);
            selected.setStatus(WaitlistStatus.OFFERED);
            selected.setOfferVersion(version);
            selected.setOfferedAt(now);
            Instant deadline = now.plus(properties.getOfferTtl());
            if (deadline.isAfter(slot.getStartAt())) deadline = slot.getStartAt();
            selected.setOfferExpiresAt(deadline);
            entries.saveAndFlush(selected);
            audit(
                    selected,
                    actor,
                    "OFFERED",
                    WaitlistStatus.WAITING,
                    "Policy " + policy.getName() + "; run " + run,
                    null);
        }
        // CẦN GIỮ: mọi business locks và snapshot writes hoàn tất trước publish advisory.
        publishExpired(expired);
        if (selected != null) publish(selected, "waitlist.offered");
        return new IssuedOffer(selected == null ? null : queueResponse(selected, null, now), run);
    }

    @UnitOfWork
    public BookingResponse override(
            AccessIdentity jwt,
            UUID slotId,
            eiu.officehours.application.dto.request.AllocationOverrideRequest request) {
        UUID lecturerId = slotLecturer(slotId);
        List<UUID> ids = new ArrayList<>(List.of(actorId(jwt), lecturerId, request.getStudentId()));
        ids.addAll(
                jdbc.query(
                        "WaitlistService.override.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        slotId));
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        if (actor.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
        User student = locked.get(request.getStudentId());
        if (!student.isActive() || student.getRole() != UserRole.STUDENT)
            throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
        semesters.lockForScheduling();
        Slot slot = lockSlot(slotId);
        Instant now = clock.instant();
        WaitlistEntry target =
                entries.findBySlotIdAndStudentId(slotId, student.getId()).orElse(null);
        String reason = request.getReason().strip();
        if (target != null && target.getStatus() == WaitlistStatus.FULFILLED) {
            if (target.getFulfilledBookingId() != null
                    && allocationAudit.overrideRetry(target.getId(), actor.getId(), reason))
                return bookingService.detail(jwt, target.getFulfilledBookingId());
            throw new AppException(AllocationPolicyError.ALLOCATION_OVERRIDE_CONFLICT);
        }
        if (slot.getStatus() != SlotStatus.OPEN
                || !slot.isPublished()
                || !slot.getStartAt().isAfter(now)
                || Boolean.TRUE.equals(
                        jdbc.queryForObject("WaitlistService.override.2", Boolean.class, slotId)))
            throw new AppException(AllocationPolicyError.SLOT_NOT_FREE);
        List<WaitlistEntry> offered =
                entries.findDispatchQueueForUpdate(
                        slotId, WaitlistStatus.WAITING, WaitlistStatus.OFFERED);
        List<WaitlistEntry> withdrawn = new ArrayList<>();
        for (WaitlistEntry row : offered)
            if (row.getStatus() == WaitlistStatus.OFFERED) {
                if (!locked.containsKey(row.getStudent().getId()))
                    throw new AppException(WaitlistEntryError.WAITLIST_CHANGED);
                row.setStatus(WaitlistStatus.CANCELLED);
                row.setOfferVersion(Math.addExact(row.getOfferVersion(), 1));
                entries.saveAndFlush(row);
                audit(
                        row,
                        actor,
                        "LEFT",
                        WaitlistStatus.OFFERED,
                        "Administrator reassignment",
                        null);
                if (!row.getStudent().getId().equals(student.getId())) withdrawn.add(row);
            }
        if (target == null) {
            target =
                    entries.saveAndFlush(
                            WaitlistEntry.builder()
                                    .slot(slot)
                                    .student(student)
                                    .requestedAt(now)
                                    .build());
            audit(target, actor, "JOINED", null, "Administrator assignment", null);
        }
        WaitlistStatus before = target.getStatus();
        target.setStatus(WaitlistStatus.OFFERED);
        target.setOfferVersion(Math.addExact(target.getOfferVersion(), 1));
        target.setOfferedAt(now);
        target.setOfferExpiresAt(now.plus(properties.getOfferTtl()));
        target.setPriorityScore(null);
        entries.saveAndFlush(target);
        BookingResponse booking =
                bookingService.assignWaitlistByAdmin(target, student, actor, reason);
        target.setStatus(WaitlistStatus.FULFILLED);
        target.setFulfilledBookingId(booking.getId());
        entries.saveAndFlush(target);
        audit(target, actor, "ACCEPTED", before, "Administrator assignment", booking.getId());
        allocationAudit.recordOverride(slot, actor, target, reason, now);
        for (WaitlistEntry row : withdrawn)
            notifications.publish(
                    row.getStudent(),
                    "waitlist.expired",
                    mapper.writeValueAsString(
                            Map.of(
                                    "waitlistId",
                                    row.getId(),
                                    "offerVersion",
                                    row.getOfferVersion(),
                                    "lecturerName",
                                    slot.getLecturer().getFullName(),
                                    "startAt",
                                    slot.getStartAt(),
                                    "administratorReassignment",
                                    true)),
                    null);
        return booking;
    }

    private void publishExpired(List<WaitlistEntry> rows) {
        for (WaitlistEntry row : rows) publish(row, "waitlist.expired");
    }

    public List<UUID> expiryCandidates() {
        return jdbc.query(
                "WaitlistService.expiryCandidates.1",
                (row, index) -> row.getObject(1, UUID.class),
                clock.instant(),
                properties.getBatchSize());
    }

    public List<UUID> offerCandidates() {
        return jdbc.query(
                "WaitlistService.offerCandidates.1",
                (row, index) -> row.getObject(1, UUID.class),
                clock.instant(),
                clock.instant().minusSeconds(60),
                properties.getBatchSize());
    }

    @UnitOfWork
    public void expireDue(UUID id) {
        Identity identity = identity(id);
        lockUsers(null, List.of(identity.studentId, identity.lecturerId));
        semesters.lockForScheduling();
        lockSlot(identity.slotId);
        WaitlistEntry entry = entries.findLockedById(id).orElse(null);
        if (entry != null
                && entry.getStatus() == WaitlistStatus.OFFERED
                && expired(entry, clock.instant())) expire(entry, null);
    }

    private void markExpired(WaitlistEntry entry, User actor) {
        entry.setStatus(WaitlistStatus.EXPIRED);
        entries.saveAndFlush(entry);
        audit(entry, actor, "EXPIRED", WaitlistStatus.OFFERED, "Offer deadline reached", null);
    }

    private void expire(WaitlistEntry entry, User actor) {
        markExpired(entry, actor);
        publish(entry, "waitlist.expired");
    }

    private void publish(WaitlistEntry entry, String type) {
        notifications.publish(
                entry.getStudent(),
                type,
                mapper.writeValueAsString(
                        Map.of(
                                "waitlistId",
                                entry.getId(),
                                "offerVersion",
                                entry.getOfferVersion(),
                                "lecturerName",
                                entry.getSlot().getLecturer().getFullName(),
                                "startAt",
                                entry.getSlot().getStartAt())),
                null);
    }

    private void audit(
            WaitlistEntry entry,
            User actor,
            String action,
            WaitlistStatus before,
            String reason,
            UUID bookingId) {
        events.save(
                WaitlistEvent.builder()
                        .waitlistEntry(entry)
                        .actorId(actor == null ? null : actor.getId())
                        .action(action)
                        .fromStatus(before)
                        .toStatus(entry.getStatus())
                        .offerVersion(entry.getOfferVersion())
                        .bookingId(bookingId)
                        .reason(reason)
                        .occurredAt(clock.instant())
                        .build());
    }

    private WaitlistEntry lockOwned(AccessIdentity jwt, UUID id) {
        Identity identity = identity(id);
        Map<UUID, User> locked =
                lockUsers(jwt, List.of(actorId(jwt), identity.studentId, identity.lecturerId));
        User actor = locked.get(actorId(jwt));
        requireStudent(actor);
        if (!actor.getId().equals(identity.studentId))
            throw new AppException(WaitlistEntryError.WAITLIST_ENTRY_NOT_FOUND);
        semesters.lockForScheduling();
        lockSlot(identity.slotId);
        return entries.findLockedById(id)
                .orElseThrow(() -> new AppException(WaitlistEntryError.WAITLIST_ENTRY_NOT_FOUND));
    }

    private Identity identity(UUID id) {
        List<Identity> found =
                jdbc.query(
                        "WaitlistService.identity.1",
                        (row, index) ->
                                new Identity(
                                        row.getObject(1, UUID.class),
                                        row.getObject(2, UUID.class),
                                        row.getObject(3, UUID.class)),
                        id);
        if (found.isEmpty()) throw new AppException(WaitlistEntryError.WAITLIST_ENTRY_NOT_FOUND);
        return found.get(0);
    }

    private UUID slotLecturer(UUID id) {
        List<UUID> found =
                jdbc.query(
                        "WaitlistService.slotLecturer.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        id);
        if (found.isEmpty()) throw new AppException(SlotError.SLOT_NOT_FOUND);
        return found.get(0);
    }

    private Map<UUID, User> lockUsers(AccessIdentity jwt, Collection<UUID> ids) {
        if (jwt != null && "ADMIN".equals(jwt.getClaimAsString("role")))
            jdbc.execute("WaitlistService.lockUsers.1");
        List<UUID> sorted = new ArrayList<>(new HashSet<>(ids));
        sorted.sort(Comparator.comparing(UUID::toString));
        Map<UUID, User> result = new HashMap<>();
        // CẦN GIỮ: cùng P7/P8, không attach entity trước khóa; FK notification chỉ cần KEY SHARE.
        for (UUID id : sorted) {
            List<UUID> held =
                    jdbc.query(
                            "WaitlistService.lockUsers.2",
                            (row, index) -> row.getObject(1, UUID.class),
                            id);
            if (held.isEmpty()) throw new AppException(WaitlistEntryError.WAITLIST_CHANGED);
            result.put(id, users.findById(id).orElseThrow());
        }
        if (jwt != null && !AccountIdentity.matches(result.get(actorId(jwt)), jwt))
            throw new AppException(AuthError.UNAUTHENTICATED);
        return result;
    }

    private Slot lockSlot(UUID id) {
        return slots.findLockedById(id)
                .orElseThrow(() -> new AppException(SlotError.SLOT_NOT_FOUND));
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

    private void requireStudent(User user) {
        if (user.getRole() != UserRole.STUDENT) throw new AppException(AuthError.ACCESS_DENIED);
    }

    private void requireInstructor(User actor, UUID lecturerId) {
        if (actor.getRole() != UserRole.ADMIN
                && !(actor.getRole() == UserRole.LECTURER && actor.getId().equals(lecturerId)))
            throw new AppException(AuthError.ACCESS_DENIED);
    }

    private void version(WaitlistEntry entry, WaitlistOfferRequest request) {
        if (entry.getOfferVersion() != request.getOfferVersion())
            throw new AppException(WaitlistEntryError.WAITLIST_OFFER_CHANGED);
    }

    private void requireOffered(WaitlistEntry entry) {
        if (entry.getStatus() != WaitlistStatus.OFFERED)
            throw new AppException(WaitlistEntryError.INVALID_WAITLIST_TRANSITION);
    }

    private boolean expired(WaitlistEntry entry, Instant now) {
        return entry.getOfferExpiresAt() == null || !entry.getOfferExpiresAt().isAfter(now);
    }

    private List<WaitlistEntry> visible(List<UUID> ids) {
        if (ids.isEmpty()) return List.of();
        if (entries.countVisibleQueues(ids, WaitlistStatus.WAITING, WaitlistStatus.OFFERED) > 5000)
            throw new AppException(WaitlistEntryError.WAITLIST_QUERY_LIMIT);
        return entries.findVisibleQueues(ids, WaitlistStatus.WAITING, WaitlistStatus.OFFERED);
    }

    private Map<UUID, Integer> positions(List<UUID> slotIds) {
        Map<UUID, Integer> result = new HashMap<>();
        Map<UUID, Integer> counters = new HashMap<>();
        for (WaitlistEntry row : visible(new ArrayList<>(new HashSet<>(slotIds))))
            if (row.getStatus() == WaitlistStatus.WAITING) {
                int position = counters.getOrDefault(row.getSlot().getId(), 0) + 1;
                counters.put(row.getSlot().getId(), position);
                result.put(row.getId(), position);
            }
        return result;
    }

    private List<WaitlistQueueResponse> queueResponses(List<WaitlistEntry> rows, Instant now) {
        List<WaitlistQueueResponse> result = new ArrayList<>();
        int position = 0;
        for (WaitlistEntry row : rows)
            result.add(
                    queueResponse(
                            row,
                            row.getStatus() == WaitlistStatus.WAITING ? ++position : null,
                            now));
        return result;
    }

    private WaitlistQueueResponse queueResponse(
            WaitlistEntry entry, Integer position, Instant now) {
        return new WaitlistQueueResponse(
                entry.getId(),
                entry.getStudent().getId(),
                entry.getStudent().getFullName(),
                entry.getStudent().getEmail(),
                entry.getRequestedAt(),
                position,
                entry.getStatus(),
                entry.getOfferVersion(),
                entry.getOfferExpiresAt(),
                entry.getStatus() == WaitlistStatus.OFFERED && expired(entry, now));
    }

    private WaitlistResponse response(
            WaitlistEntry entry, Map<UUID, Integer> positions, Instant now) {
        Slot slot = entry.getSlot();
        String label =
                slot.getStartAt()
                                .atZone(institutionZone)
                                .format(
                                        DateTimeFormatter.ofPattern(
                                                "EEE dd/MM HH:mm", Locale.ENGLISH))
                        + "–"
                        + slot.getEndAt()
                                .atZone(institutionZone)
                                .format(DateTimeFormatter.ofPattern("HH:mm"));
        return new WaitlistResponse(
                entry.getId(),
                slot.getId(),
                slot.getLecturer().getId(),
                slot.getLecturer().getFullName(),
                slot.getLecturer().getDepartment(),
                label,
                positions.get(entry.getId()),
                entry.getStatus(),
                slot.getStartAt(),
                slot.getEndAt(),
                entry.getRequestedAt(),
                entry.getOfferedAt() == null ? null : slot.getStartAt(),
                entry.getOfferExpiresAt(),
                entry.getOfferVersion(),
                entry.getFulfilledBookingId(),
                entry.getStatus() == WaitlistStatus.OFFERED && expired(entry, now));
    }
}
