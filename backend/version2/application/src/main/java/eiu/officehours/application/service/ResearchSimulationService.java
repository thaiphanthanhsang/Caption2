package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.SyntheticDemandRequest;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.validation.AllocationPolicyValidator;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.SyntheticDemandError;

import lombok.*;

import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

/** Mô phỏng thuần trên dataset đã lưu, không tạo user/booking/notification thật. */
@RequiredArgsConstructor
public class ResearchSimulationService {
    public static final String VERSION = "officehours-research-v1";
    private static final Instant BASE = Instant.parse("2026-01-05T00:00:00Z");
    private final AllocationEngine engine;
    private final AllocationPolicyValidator validator;
    private final ResearchMetricsService metrics;

    public SyntheticDataset generate(SyntheticDemandRequest request) {
        int seed = request.getSeed().asInt(),
                students = request.getNumStudents().asInt(),
                lecturers = request.getNumLecturers().asInt();
        if ((long) students * lecturers * 8 > 100000)
            throw new AppException(SyntheticDemandError.RESEARCH_WORK_LIMIT);
        double skew = request.getPopularitySkew().doubleValue();
        List<UUID> population = new ArrayList<>();
        for (int student = 0; student < students; student++)
            population.add(id(seed, "student:" + student));
        List<SyntheticSlot> slots = new ArrayList<>();
        for (int week = 0; week < 8; week++)
            for (int lecturer = 0; lecturer < lecturers; lecturer++) {
                UUID lecturerId = id(seed, "lecturer:" + lecturer),
                        slotId = id(seed, "slot:" + week + ":" + lecturer);
                // Khoảng cách tối thiểu >90m với <=100 lecturers; giải quyết một slot trước event
                // tiếp theo.
                Instant freed = BASE.plusSeconds(week * 604800L + lecturer * (604800L / lecturers));
                List<SyntheticCandidate> candidates = new ArrayList<>();
                double popularity = Math.pow((lecturers - lecturer) / (double) lecturers, skew);
                for (int student = 0; student < students; student++) {
                    UUID studentId = population.get(student);
                    String salt = slotId + ":" + studentId;
                    double affinity = engine.random(seed, "affinity:" + studentId);
                    if (engine.random(seed, "join:" + salt) >= 0.05 + 0.65 * affinity * popularity)
                        continue;
                    double uniform = engine.random(seed, "wait:" + salt);
                    long wait;
                    if (request.getArrivalPattern().equals("BURST_BEFORE_DEADLINE"))
                        wait = Math.round(Math.pow(uniform, 3) * 86400);
                    else if (request.getArrivalPattern().equals("POISSON"))
                        wait =
                                Math.min(
                                        604800,
                                        Math.round(
                                                -Math.log(Math.max(1e-12, 1 - uniform)) * 86400));
                    else wait = Math.round(uniform * 604800);
                    double outcome = engine.random(seed, "response:" + salt);
                    String response =
                            outcome < 0.04 ? "TIMEOUT" : outcome < 0.12 ? "DECLINE" : "ACCEPT";
                    int delay = 5 + (int) Math.floor(engine.random(seed, "delay:" + salt) * 595);
                    candidates.add(
                            new SyntheticCandidate(
                                    id(seed, "candidate:" + salt),
                                    studentId,
                                    freed.minusSeconds(wait),
                                    response,
                                    delay));
                }
                candidates.sort(
                        Comparator.comparing(SyntheticCandidate::getRequestedAt)
                                .thenComparing(c -> c.getWaitlistEntryId().toString()));
                slots.add(
                        new SyntheticSlot(
                                slotId,
                                lecturerId,
                                freed,
                                freed.plusSeconds(3600),
                                freed.plusSeconds(5400),
                                candidates));
            }
        return new SyntheticDataset(VERSION, BASE, students, lecturers, population, slots);
    }

    private UUID id(int seed, String salt) {
        return UUID.nameUUIDFromBytes(
                (VERSION + ":" + seed + ":" + salt).getBytes(StandardCharsets.UTF_8));
    }

    @Getter
    @AllArgsConstructor
    private static class Grant {
        UUID lecturer;
        Instant start;
        Instant end;
        Instant grantedAt;
    }

    public ResearchSimulationResult simulate(
            SyntheticDataset dataset, String policy, JsonNode config, int seed) {
        JsonNode normalized = validator.normalize(policy, config);
        int windowDays = normalized.path("windowDays").asInt(30);
        Map<UUID, List<Grant>> history = new HashMap<>();
        for (UUID student : dataset.getStudents()) history.put(student, new ArrayList<>());
        List<ResearchAttempt> attempts = new ArrayList<>();
        List<ResearchEventOutcome> events = new ArrayList<>();
        List<Double> waits = new ArrayList<>(), fillTimes = new ArrayList<>();
        int offers = 0, rejected = 0, filled = 0, work = 0;
        for (SyntheticSlot slot : dataset.getSlots()) {
            List<SyntheticCandidate> waiting = new ArrayList<>(slot.getCandidates());
            Instant now = slot.getFreedAt(), filledAt = null;
            UUID filledStudent = null;
            int attempt = 0;
            while (!waiting.isEmpty() && now.isBefore(slot.getStartAt())) {
                List<AllocationCandidateInput> inputs = new ArrayList<>();
                for (SyntheticCandidate candidate : waiting) {
                    if (++work > 200000)
                        throw new AppException(SyntheticDemandError.RESEARCH_WORK_LIMIT);
                    Instant lastThis = null, lastAny = null;
                    int access = 0;
                    boolean eligible = true;
                    for (Grant grant : history.get(candidate.getStudentId())) {
                        if (!grant.grantedAt.isBefore(now.minus(Duration.ofDays(windowDays)))
                                && !grant.grantedAt.isAfter(now)) access++;
                        if (!grant.end.isAfter(now)) {
                            if (lastAny == null || grant.end.isAfter(lastAny)) lastAny = grant.end;
                            if (grant.lecturer.equals(slot.getLecturerId())
                                    && (lastThis == null || grant.end.isAfter(lastThis)))
                                lastThis = grant.end;
                        }
                        if (slot.getStartAt().isBefore(grant.end)
                                && slot.getEndAt().isAfter(grant.start)) eligible = false;
                    }
                    inputs.add(
                            new AllocationCandidateInput(
                                    candidate.getWaitlistEntryId(),
                                    candidate.getStudentId(),
                                    "Synthetic student",
                                    null,
                                    candidate.getRequestedAt(),
                                    days(lastThis, now),
                                    days(lastAny, now),
                                    access,
                                    eligible,
                                    eligible ? null : "MEETING_CONFLICT"));
                }
                int runSeed =
                        (int)
                                (long)
                                        (engine.random(seed, slot.getId() + ":" + attempt++)
                                                * 4294967296d);
                List<AllocationCandidateScore> scores =
                        engine.evaluate(policy, normalized, runSeed, now, inputs);
                UUID winner = engine.winner(scores);
                if (winner == null) {
                    attempts.add(
                            new ResearchAttempt(
                                    slot.getId(),
                                    slot.getLecturerId(),
                                    now,
                                    runSeed,
                                    scores,
                                    null,
                                    null,
                                    null,
                                    null,
                                    "NO_ELIGIBLE"));
                    break;
                }
                SyntheticCandidate selected = null;
                for (SyntheticCandidate candidate : waiting)
                    if (candidate.getWaitlistEntryId().equals(winner)) selected = candidate;
                if (selected == null) throw new IllegalStateException("Winner not in dataset");
                offers++;
                Instant deadline = now.plusSeconds(900);
                if (deadline.isAfter(slot.getStartAt())) deadline = slot.getStartAt();
                Instant response =
                        selected.getResponseOutcome().equals("TIMEOUT")
                                ? deadline
                                : now.plusSeconds(selected.getResponseSeconds());
                String outcome =
                        !response.isBefore(deadline)
                                ? "EXPIRED"
                                : selected.getResponseOutcome().equals("ACCEPT")
                                        ? "ACCEPTED"
                                        : "DECLINED";
                if (response.isAfter(deadline)) response = deadline;
                attempts.add(
                        new ResearchAttempt(
                                slot.getId(),
                                slot.getLecturerId(),
                                now,
                                runSeed,
                                scores,
                                selected.getStudentId(),
                                selected.getWaitlistEntryId(),
                                selected.getRequestedAt(),
                                response,
                                outcome));
                waiting.remove(selected);
                if (outcome.equals("ACCEPTED")) {
                    filled++;
                    filledStudent = selected.getStudentId();
                    filledAt = response;
                    history.get(filledStudent)
                            .add(
                                    new Grant(
                                            slot.getLecturerId(),
                                            slot.getStartAt(),
                                            slot.getEndAt(),
                                            response));
                    waits.add(
                            (double)
                                    Duration.between(selected.getRequestedAt(), response)
                                            .toSeconds());
                    fillTimes.add(
                            (double) Duration.between(slot.getFreedAt(), response).toSeconds());
                    break;
                }
                rejected++;
                now = response;
            }
            events.add(
                    new ResearchEventOutcome(
                            slot.getId(),
                            slot.getLecturerId(),
                            slot.getFreedAt(),
                            slot.getStartAt(),
                            slot.getEndAt(),
                            filledStudent,
                            filledAt));
        }
        double[] wins = new double[dataset.getNumStudents()],
                lecturerAccess = new double[dataset.getNumStudents()];
        int withAccess = 0;
        for (int i = 0; i < dataset.getStudents().size(); i++) {
            List<Grant> grants = history.get(dataset.getStudents().get(i));
            wins[i] = grants.size();
            Set<UUID> lecturers = new HashSet<>();
            for (Grant grant : grants) lecturers.add(grant.lecturer);
            lecturerAccess[i] = lecturers.size();
            if (!grants.isEmpty()) withAccess++;
        }
        ResearchMetricsResponse result =
                new ResearchMetricsResponse(
                        policy,
                        dataset.getNumStudents(),
                        dataset.getSlots().size(),
                        filled,
                        offers,
                        rejected,
                        metrics.round(metrics.gini(wins), 4),
                        metrics.round(metrics.gini(lecturerAccess), 4),
                        metrics.round(metrics.positiveRatio(wins), 4),
                        metrics.round(metrics.percent(withAccess, dataset.getNumStudents()), 2),
                        metrics.round(metrics.percent(filled, dataset.getSlots().size()), 2),
                        (int) Math.round(metrics.mean(fillTimes)),
                        metrics.round(metrics.percent(rejected, offers), 2),
                        (int) Math.round(metrics.mean(waits)),
                        metrics.round(metrics.variance(waits), 4));
        return new ResearchSimulationResult(result, attempts, events);
    }

    private Double days(Instant previous, Instant now) {
        return previous == null ? null : Duration.between(previous, now).toMillis() / 86400000d;
    }
}
