package eiu.officehours.application.service;

import eiu.officehours.application.dto.response.SlotRegenerationResponse;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.validation.AvailabilityValidator;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.AvailabilityRuleError;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** Sinh kế hoạch trước rồi đối chiếu với slot hiện hữu, không xóa trắng để sinh lại. */
@RequiredArgsConstructor
public class SlotGenerationService {
    private static final int MAXIMUM_CANDIDATES = 20000;
    private final AvailabilityRuleRepository ruleRepository;
    private final AvailabilityExceptionRepository exceptionRepository;
    private final ScheduleEntryRepository scheduleEntryRepository;
    private final SlotRepository slotRepository;
    private final AvailabilityValidator availabilityValidator;
    private final Clock clock;
    private final ZoneId institutionZone;

    // CẦN GIỮ: caller phải đang giữ user lock và shared semester catalog lock.
    // MANDATORY không tự mở transaction mới; tránh một lần gọi ngoài transaction ghi dở dang.
    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public SlotRegenerationResponse regenerate(User lecturer) {
        return regenerate(lecturer, null, null);
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public SlotRegenerationResponse regenerate(
            User lecturer, UUID excludedRuleId, UUID excludedExceptionId) {
        Instant now = clock.instant();
        List<Slot> desired = buildPlan(lecturer, now, excludedRuleId, excludedExceptionId);
        Map<List<Instant>, Slot> remaining = new LinkedHashMap<>();
        for (Slot candidate : desired) remaining.put(key(candidate), candidate);
        List<Slot> existing = slotRepository.findFutureForUpdate(lecturer.getId(), now);
        Set<UUID> referenced = new HashSet<>(slotRepository.findReferencedIds(lecturer.getId()));
        List<Slot> deleted = new ArrayList<>();
        List<Slot> retained = new ArrayList<>();
        int updatedCount = 0;
        int withdrawnCount = 0;

        for (Slot slot : existing) {
            // Slot đang diễn ra là chướng ngại cố định, không phải slot tương lai để sinh lại.
            if (!slot.getStartAt().isAfter(now)) {
                if (slot.getRule() != null && slot.getRule().getId().equals(excludedRuleId))
                    slot.setRule(null);
                if (slot.getException() != null
                        && slot.getException().getId().equals(excludedExceptionId))
                    slot.setException(null);
                retained.add(slot);
                continue;
            }
            Slot candidate = remaining.remove(key(slot));
            boolean hasHistory = referenced.contains(slot.getId());
            boolean managed =
                    slot.getRule() != null || slot.getException() != null || !slot.isPublished();
            if (candidate == null && managed && !hasHistory) {
                deleted.add(slot);
                continue;
            }
            boolean changed = false;
            boolean wasPublished = slot.isPublished();
            if (candidate != null) {
                changed = applyDefinition(slot, candidate, !hasHistory && managed);
            } else if (managed && slot.isPublished()) {
                slot.setPublished(false);
                changed = true;
            }
            // Parent chuẩn bị xóa: bỏ FK trên các entity đã load để Hibernate không giữ
            // tham chiếu đến entity DELETED; FK SET NULL xử lý các slot quá khứ chưa load.
            if (slot.getRule() != null && slot.getRule().getId().equals(excludedRuleId)) {
                slot.setRule(null);
                changed = true;
            }
            if (slot.getException() != null
                    && slot.getException().getId().equals(excludedExceptionId)) {
                slot.setException(null);
                changed = true;
            }
            if (changed) updatedCount++;
            if (wasPublished && !slot.isPublished()) withdrawnCount++;
            retained.add(slot);
        }
        slotRepository.deleteAll(deleted);
        // CẦN GIỮ: exclusion constraint vẫn bảo vệ mọi slot, kể cả CLOSED.
        // Flush DELETE trước INSERT khi đổi độ dài/lưới slot; transaction vẫn atomic.
        slotRepository.flush();
        List<Slot> created = new ArrayList<>();
        for (Slot candidate : remaining.values()) {
            boolean occupied = false;
            for (Slot anchor : retained) {
                if (overlaps(
                        candidate.getStartAt(),
                        candidate.getEndAt(),
                        anchor.getStartAt(),
                        anchor.getEndAt())) {
                    occupied = true;
                    break;
                }
            }
            // Slot có lịch sử là mốc cố định. Bỏ candidate chồng nó, không dời/chia/xóa lịch sử.
            if (!occupied) created.add(candidate);
        }
        slotRepository.saveAll(created);
        slotRepository.flush();
        return new SlotRegenerationResponse(
                created.size(), updatedCount, deleted.size(), withdrawnCount, retained.size());
    }

    private List<Slot> buildPlan(
            User lecturer, Instant now, UUID excludedRuleId, UUID excludedExceptionId) {
        List<AvailabilityException> exceptions = new ArrayList<>();
        for (AvailabilityException exception :
                exceptionRepository.findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
                        lecturer.getId())) {
            if (!exception.getId().equals(excludedExceptionId)) exceptions.add(exception);
        }
        List<ScheduleEntry> schedule = scheduleEntryRepository.findByUserId(lecturer.getId());
        List<Slot> candidates = new ArrayList<>();
        int attempts = 0;
        LocalDate today = now.atZone(institutionZone).toLocalDate();
        for (AvailabilityRule rule :
                ruleRepository.findByLecturerIdOrderByEffectiveFromAscIdAsc(lecturer.getId())) {
            if (rule.getId().equals(excludedRuleId)) continue;
            availabilityValidator.validateRule(rule);
            LocalDate first = rule.getEffectiveFrom();
            if (first.isBefore(today)) first = today;
            first = first.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(rule.getDayOfWeek())));
            LocalDate last = rule.getEffectiveTo();
            if (last == null) last = rule.getSemester().getEndDate();
            for (LocalDate date = first; !date.isAfter(last); date = date.plusWeeks(1)) {
                LocalDateTime windowEnd = date.atTime(rule.getEndTime());
                // Dùng LocalDateTime thay LocalTime.plusMinutes để không vòng về 00:00 và lặp vô
                // hạn.
                for (LocalDateTime start = date.atTime(rule.getStartTime());
                        !start.plusMinutes(rule.getSlotMinutes()).isAfter(windowEnd);
                        start = start.plusMinutes(rule.getSlotMinutes())) {
                    if (++attempts > MAXIMUM_CANDIDATES)
                        throw new AppException(AvailabilityRuleError.AVAILABILITY_LIMIT_EXCEEDED);
                    LocalTime end = start.plusMinutes(rule.getSlotMinutes()).toLocalTime();
                    Instant startAt = start.atZone(institutionZone).toInstant();
                    if (!startAt.isAfter(now)
                            || blocked(exceptions, date, start.toLocalTime(), end)
                            || busy(schedule, date, start.toLocalTime(), end)) continue;
                    candidates.add(
                            Slot.builder()
                                    .lecturer(lecturer)
                                    .rule(rule)
                                    .startAt(startAt)
                                    .endAt(
                                            start.plusMinutes(rule.getSlotMinutes())
                                                    .atZone(institutionZone)
                                                    .toInstant())
                                    .capacity(rule.getCapacity())
                                    .meetingUrl(rule.getMeetingUrl())
                                    .build());
                }
            }
        }
        for (AvailabilityException exception : exceptions) {
            if (exception.getType() != ExceptionType.ADD) continue;
            Instant start =
                    exception
                            .getExceptionDate()
                            .atTime(exception.getStartTime())
                            .atZone(institutionZone)
                            .toInstant();
            if (!start.isAfter(now)) continue;
            if (++attempts > MAXIMUM_CANDIDATES)
                throw new AppException(AvailabilityRuleError.AVAILABILITY_LIMIT_EXCEEDED);
            // ADD mở lại giờ trong BLOCK; lịch dạy vẫn luôn được ưu tiên như API baseline.
            if (busy(
                    schedule,
                    exception.getExceptionDate(),
                    exception.getStartTime(),
                    exception.getEndTime())) continue;
            candidates.add(
                    Slot.builder()
                            .lecturer(lecturer)
                            .exception(exception)
                            .startAt(start)
                            .endAt(
                                    exception
                                            .getExceptionDate()
                                            .atTime(exception.getEndTime())
                                            .atZone(institutionZone)
                                            .toInstant())
                            .capacity(exception.getCapacity())
                            .meetingUrl(exception.getMeetingUrl())
                            .build());
        }
        candidates.sort(Comparator.comparing(Slot::getStartAt).thenComparing(Slot::getEndAt));
        Slot previous = null;
        for (Slot candidate : candidates) {
            if (previous != null && candidate.getStartAt().isBefore(previous.getEndAt())) {
                throw new AppException(AvailabilityRuleError.AVAILABILITY_OVERLAP);
            }
            previous = candidate;
        }
        return candidates;
    }

    public boolean busy(
            List<ScheduleEntry> schedule, LocalDate date, LocalTime start, LocalTime end) {
        for (ScheduleEntry entry : schedule) {
            if (entry.getDayOfWeek() == date.getDayOfWeek().getValue()
                    && !date.isBefore(entry.getSemester().getStartDate())
                    && !date.isAfter(entry.getSemester().getEndDate())
                    && start.isBefore(entry.getEndTime())
                    && end.isAfter(entry.getStartTime())) return true;
        }
        return false;
    }

    private boolean blocked(
            List<AvailabilityException> exceptions,
            LocalDate date,
            LocalTime start,
            LocalTime end) {
        for (AvailabilityException exception : exceptions) {
            if (exception.getType() == ExceptionType.BLOCK
                    && exception.getExceptionDate().equals(date)
                    && start.isBefore(exception.getEndTime())
                    && end.isAfter(exception.getStartTime())) return true;
        }
        return false;
    }

    private List<Instant> key(Slot slot) {
        return List.of(slot.getStartAt(), slot.getEndAt());
    }

    private boolean overlaps(Instant start, Instant end, Instant otherStart, Instant otherEnd) {
        return start.isBefore(otherEnd) && end.isAfter(otherStart);
    }

    private boolean applyDefinition(Slot slot, Slot candidate, boolean updateMetadata) {
        UUID ruleId = null, exceptionId = null, wantedRuleId = null, wantedExceptionId = null;
        if (slot.getRule() != null) ruleId = slot.getRule().getId();
        if (slot.getException() != null) exceptionId = slot.getException().getId();
        if (candidate.getRule() != null) wantedRuleId = candidate.getRule().getId();
        if (candidate.getException() != null) wantedExceptionId = candidate.getException().getId();
        boolean changed =
                !slot.isPublished()
                        || !Objects.equals(ruleId, wantedRuleId)
                        || !Objects.equals(exceptionId, wantedExceptionId);
        slot.setPublished(true);
        slot.setRule(candidate.getRule());
        slot.setException(candidate.getException());
        if (updateMetadata) {
            if (!Objects.equals(slot.getMeetingUrl(), candidate.getMeetingUrl())
                    || slot.getStatus() != SlotStatus.OPEN) changed = true;
            if (slot.getCapacity() != candidate.getCapacity()) changed = true;
            slot.setCapacity(candidate.getCapacity());
            slot.setMeetingUrl(candidate.getMeetingUrl());
            slot.setStatus(SlotStatus.OPEN);
        }
        // Có booking/waitlist: chỉ đổi nguồn/cờ công bố; không thay link/capacity/status đã lưu.
        return changed;
    }
}
