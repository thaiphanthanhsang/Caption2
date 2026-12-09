package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import java.time.*;
import java.util.*;

/** Snapshot chỉ sống trong một request; không cache lịch cá nhân của nhiều user cùng nhau. */
@RequiredArgsConstructor
public class ConflictService {
    private final ScheduleEntryRepository scheduleEntryRepository;
    private final BookingRepository bookingRepository;
    private final AvailabilityExceptionRepository exceptionRepository;
    private final WaitlistEntryRepository waitlistEntryRepository;
    private final BookingParticipantRepository participantRepository;
    private final ZoneId institutionZone;

    @RequiredArgsConstructor
    public static class Context {
        private final Semester semester;
        private final Instant now;
        private UUID studentId;
        private final Map<UUID, List<ScheduleEntry>> schedules = new HashMap<>();
        private final Map<UUID, List<Slot>> lecturerBookings = new HashMap<>();
        private final Map<UUID, List<AvailabilityException>> exceptions = new HashMap<>();
        private final List<Slot> studentBookings = new ArrayList<>();
        private final Set<UUID> activeRequests = new HashSet<>();
        private final Set<UUID> heldSlots = new HashSet<>();
        private final Set<UUID> queuedSlots = new HashSet<>();
    }

    @Getter
    @AllArgsConstructor
    public static class Assessment {
        private final boolean available;
        private final boolean conflict;

        public boolean isRequestable() {
            return available && !conflict;
        }
    }

    // CẦN GIỮ: query theo batch, không gọi repository bên trong vòng lặp assess từng slot.
    // P7 phải chuẩn bị/kiểm lại sau khi giữ user/slot lock; GET không giữ chỗ cho người dùng.
    @UnitOfWork(readOnly = true)
    public Context prepare(
            List<Slot> slots,
            User requester,
            Semester semester,
            Instant from,
            Instant to,
            Instant now) {
        Context context = new Context(semester, now);
        if (requester != null && requester.getRole() == UserRole.STUDENT)
            context.studentId = requester.getId();
        if (slots.isEmpty()) return context;
        Set<UUID> lecturerIds = new HashSet<>();
        List<UUID> slotIds = new ArrayList<>();
        for (Slot slot : slots) {
            lecturerIds.add(slot.getLecturer().getId());
            slotIds.add(slot.getId());
        }
        List<UUID> owners = new ArrayList<>(lecturerIds);
        if (context.studentId != null && !owners.contains(context.studentId))
            owners.add(context.studentId);
        LocalDate first = from.atZone(institutionZone).toLocalDate();
        LocalDate end = to.atZone(institutionZone).toLocalDate();
        for (ScheduleEntry entry :
                scheduleEntryRepository.findForConflictCheck(owners, first, end.plusDays(1))) {
            context.schedules
                    .computeIfAbsent(entry.getUser().getId(), ignored -> new ArrayList<>())
                    .add(entry);
        }
        for (Booking booking :
                bookingRepository.findLecturerCommitments(
                        new ArrayList<>(lecturerIds), from, to, BookingStatus.CONFIRMED)) {
            context.lecturerBookings
                    .computeIfAbsent(booking.getLecturerId(), ignored -> new ArrayList<>())
                    .add(booking.getSlot());
        }
        for (AvailabilityException exception :
                exceptionRepository.findByLecturerIdInAndExceptionDateBetween(
                        new ArrayList<>(lecturerIds), first, end)) {
            context.exceptions
                    .computeIfAbsent(exception.getLecturer().getId(), ignored -> new ArrayList<>())
                    .add(exception);
        }
        context.heldSlots.addAll(
                waitlistEntryRepository.findHeldSlotIds(slotIds, now, WaitlistStatus.OFFERED));
        context.queuedSlots.addAll(
                waitlistEntryRepository.findWaitingSlotIds(slotIds, WaitlistStatus.WAITING));
        if (context.studentId != null) {
            context.studentBookings.addAll(
                    bookingRepository.findScheduleCommitments(
                            context.studentId, from, to, List.of(BookingStatus.CONFIRMED)));
            context.activeRequests.addAll(
                    bookingRepository.findStudentRequestSlotIds(
                            context.studentId,
                            from,
                            to,
                            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)));
        }
        return context;
    }

    // Existing request/reschedule không được tự trùng commitment của booking cũ.
    // Chỉ bỏ đúng slot cũ: exclusion bảo đảm không có hai CONFIRMED trên cùng slot.
    public void ignoreExistingSlot(Context context, UUID oldSlotId) {
        context.activeRequests.remove(oldSlotId);
        context.studentBookings.removeIf(slot -> slot.getId().equals(oldSlotId));
        for (List<Slot> commitments : context.lecturerBookings.values())
            commitments.removeIf(slot -> slot.getId().equals(oldSlotId));
    }

    public Assessment assess(Slot slot, Context context) {
        return assess(slot, context, false, false);
    }

    public Assessment assessExistingBooking(Slot slot, Context context) {
        return assess(slot, context, true, false);
    }

    public Assessment assessForWaitlist(Slot slot, Context context) {
        return assess(slot, context, false, true);
    }

    public boolean canJoinWaitlist(Slot slot, Context context) {
        boolean contended =
                slot.getStatus() == SlotStatus.FULL
                        || context.heldSlots.contains(slot.getId())
                        || context.queuedSlots.contains(slot.getId());
        if (!contended)
            for (Slot commitment :
                    context.lecturerBookings.getOrDefault(slot.getLecturer().getId(), List.of()))
                if (overlap(slot, commitment)) {
                    contended = true;
                    break;
                }
        return contended && assessForWaitlist(slot, context).isRequestable();
    }

    // CẦN GIỮ: chỉ caller đã khóa và chứng minh owner/version/expiry của OFFERED được gọi.
    // Không bỏ publication/source/time/student conflict cho việc tạo booking mới.
    public void ignoreHeldSlotForAcceptance(Context context, UUID slotId) {
        context.heldSlots.remove(slotId);
    }

    @UnitOfWork(readOnly = true)
    public Map<UUID, Context> prepareForStudents(
            List<Slot> slots,
            List<User> students,
            Semester semester,
            Instant from,
            Instant to,
            Instant now) {
        Context global = prepare(slots, null, semester, from, to, now);
        Map<UUID, Context> result = new HashMap<>();
        List<UUID> ids = new ArrayList<>();
        for (User student : students) {
            Context context = new Context(semester, now);
            context.studentId = student.getId();
            context.schedules.putAll(global.schedules);
            context.exceptions.putAll(global.exceptions);
            for (Map.Entry<UUID, List<Slot>> entry : global.lecturerBookings.entrySet())
                context.lecturerBookings.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            context.heldSlots.addAll(global.heldSlots);
            context.queuedSlots.addAll(global.queuedSlots);
            ids.add(student.getId());
            result.put(student.getId(), context);
        }
        if (ids.isEmpty()) return result;
        for (ScheduleEntry entry :
                scheduleEntryRepository.findForConflictCheck(
                        ids,
                        from.atZone(institutionZone).toLocalDate(),
                        to.atZone(institutionZone).toLocalDate().plusDays(1)))
            result.get(entry.getUser().getId())
                    .schedules
                    .computeIfAbsent(entry.getUser().getId(), ignored -> new ArrayList<>())
                    .add(entry);
        List<BookingStatus> statuses = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
        List<Object[]> states =
                new ArrayList<>(bookingRepository.findStudentBatchState(ids, statuses, from, to));
        states.addAll(participantRepository.findStudentBatchState(ids, statuses, from, to));
        for (Object[] row : states) {
            // Tuple có ba cột rõ ràng: student UUID, slot entity, booking status; không N+1.
            Context context = result.get((UUID) row[0]);
            Slot slot = (Slot) row[1];
            context.activeRequests.add(slot.getId());
            if (row[2] == BookingStatus.CONFIRMED) context.studentBookings.add(slot);
        }
        return result;
    }

    public Assessment assessGroupChange(Slot slot, Context context, boolean confirmed) {
        return assess(slot, context, false, false, confirmed);
    }

    private Assessment assess(
            Slot slot, Context context, boolean existingBooking, boolean queueMode) {
        return assess(slot, context, existingBooking, queueMode, false);
    }

    private Assessment assess(
            Slot slot,
            Context context,
            boolean existingBooking,
            boolean queueMode,
            boolean ownConfirmedGroup) {
        User lecturer = slot.getLecturer();
        boolean available =
                (existingBooking || slot.isPublished())
                        && (queueMode
                                ? slot.getStatus() != SlotStatus.CLOSED
                                : slot.getStatus() == SlotStatus.OPEN
                                        || (ownConfirmedGroup
                                                && slot.getStatus() == SlotStatus.FULL))
                        && slot.getStartAt().isAfter(context.now)
                        && lecturer.isActive()
                        && lecturer.getRole() == UserRole.LECTURER
                        && inSemester(slot, context.semester)
                        && (existingBooking || sourceIsValid(slot))
                        && (existingBooking
                                || slot.getRule() == null
                                || slot.getRule()
                                        .getSemester()
                                        .getId()
                                        .equals(context.semester.getId()))
                        && (queueMode || !context.heldSlots.contains(slot.getId()))
                        && !hasBlockedTime(slot, context)
                        && !scheduleConflict(
                                slot, context.schedules.getOrDefault(lecturer.getId(), List.of()));
        if (available && !queueMode) {
            for (Slot commitment :
                    context.lecturerBookings.getOrDefault(lecturer.getId(), List.of())) {
                if (overlap(slot, commitment)) {
                    available = false;
                    break;
                }
            }
        }
        boolean conflict = false;
        if (context.studentId != null) {
            conflict =
                    context.activeRequests.contains(slot.getId())
                            || scheduleConflict(
                                    slot,
                                    context.schedules.getOrDefault(context.studentId, List.of()));
            if (!conflict)
                for (Slot commitment : context.studentBookings) {
                    if (overlap(slot, commitment)) {
                        conflict = true;
                        break;
                    }
                }
        }
        return new Assessment(available, conflict);
    }

    private boolean inSemester(Slot slot, Semester semester) {
        if (semester == null) return false;
        Instant start = semester.getStartDate().atStartOfDay(institutionZone).toInstant();
        Instant end = semester.getEndDate().plusDays(1).atStartOfDay(institutionZone).toInstant();
        return !slot.getStartAt().isBefore(start) && !slot.getEndAt().isAfter(end);
    }

    private boolean sourceIsValid(Slot slot) {
        LocalDateTime start = slot.getStartAt().atZone(institutionZone).toLocalDateTime();
        LocalDateTime end = slot.getEndAt().atZone(institutionZone).toLocalDateTime();
        if (slot.getRule() != null) {
            AvailabilityRule rule = slot.getRule();
            LocalDate last = rule.getEffectiveTo();
            if (last == null) last = rule.getSemester().getEndDate();
            long minutes = Duration.between(start, end).toMinutes();
            long offset = Duration.between(rule.getStartTime(), start.toLocalTime()).toMinutes();
            return rule.getLecturer().getId().equals(slot.getLecturer().getId())
                    && start.toLocalDate().equals(end.toLocalDate())
                    && start.getDayOfWeek().getValue() == rule.getDayOfWeek()
                    && !start.toLocalDate().isBefore(rule.getEffectiveFrom())
                    && !start.toLocalDate().isAfter(last)
                    && !start.toLocalTime().isBefore(rule.getStartTime())
                    && !end.toLocalTime().isAfter(rule.getEndTime())
                    && minutes == rule.getSlotMinutes()
                    && offset % rule.getSlotMinutes() == 0
                    && start.getSecond() == 0
                    && start.getNano() == 0
                    && end.getSecond() == 0
                    && end.getNano() == 0;
        }
        if (slot.getException() != null) {
            AvailabilityException exception = slot.getException();
            return exception.getType() == ExceptionType.ADD
                    && exception.getLecturer().getId().equals(slot.getLecturer().getId())
                    && start.toLocalDate().equals(exception.getExceptionDate())
                    && end.toLocalDate().equals(exception.getExceptionDate())
                    && start.toLocalTime().equals(exception.getStartTime())
                    && end.toLocalTime().equals(exception.getEndTime());
        }
        return true; // Legacy slot không có source vẫn phải qua publication/time/conflict guards.
    }

    private boolean hasBlockedTime(Slot slot, Context context) {
        if (slot.getException() != null && slot.getException().getType() == ExceptionType.ADD)
            return false;
        for (AvailabilityException exception :
                context.exceptions.getOrDefault(slot.getLecturer().getId(), List.of())) {
            if (exception.getType() != ExceptionType.BLOCK) continue;
            Instant start =
                    exception
                            .getExceptionDate()
                            .atTime(exception.getStartTime())
                            .atZone(institutionZone)
                            .toInstant();
            Instant end =
                    exception
                            .getExceptionDate()
                            .atTime(exception.getEndTime())
                            .atZone(institutionZone)
                            .toInstant();
            if (overlap(slot.getStartAt(), slot.getEndAt(), start, end)) return true;
        }
        return false;
    }

    private boolean scheduleConflict(Slot slot, List<ScheduleEntry> entries) {
        LocalDate first = slot.getStartAt().atZone(institutionZone).toLocalDate();
        LocalDate last = slot.getEndAt().atZone(institutionZone).toLocalDate();
        for (ScheduleEntry entry : entries) {
            for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
                if (date.getDayOfWeek().getValue() != entry.getDayOfWeek()
                        || date.isBefore(entry.getSemester().getStartDate())
                        || date.isAfter(entry.getSemester().getEndDate())) continue;
                Instant start =
                        date.atTime(entry.getStartTime()).atZone(institutionZone).toInstant();
                Instant end = date.atTime(entry.getEndTime()).atZone(institutionZone).toInstant();
                if (overlap(slot.getStartAt(), slot.getEndAt(), start, end)) return true;
            }
        }
        return false;
    }

    private boolean overlap(Slot first, Slot second) {
        return overlap(
                first.getStartAt(), first.getEndAt(), second.getStartAt(), second.getEndAt());
    }

    private boolean overlap(Instant start, Instant end, Instant otherStart, Instant otherEnd) {
        return start.isBefore(otherEnd) && end.isAfter(otherStart);
    }
}
