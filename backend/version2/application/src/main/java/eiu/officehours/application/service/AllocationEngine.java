package eiu.officehours.application.service;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.validation.AllocationPolicyValidator;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.JsonNode;

import java.math.*;
import java.time.Instant;
import java.util.*;

/** Hàm tính thuần: không đọc DB/Clock và không tự sinh seed. Replay dùng đúng snapshot. */
@RequiredArgsConstructor
public class AllocationEngine {
    public static final String VERSION = "officehours-v1";
    private final AllocationPolicyValidator validator;

    public List<AllocationCandidateScore> evaluate(
            String name,
            JsonNode config,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs) {
        JsonNode normalized = validator.normalize(name, config);
        List<AllocationCandidateInput> ranked = new ArrayList<>();
        for (AllocationCandidateInput input : inputs) if (input.isEligible()) ranked.add(input);
        // CẦN GIỮ: Date trong TS có độ chính xác milliseconds; UUID dùng chuỗi, không compareTo
        // UUID signed.
        ranked.sort(
                Comparator.comparingLong(
                                (AllocationCandidateInput c) -> c.getRequestedAt().toEpochMilli())
                        .thenComparing(c -> c.getWaitlistEntryId().toString()));
        Map<UUID, Double> scores = new HashMap<>();
        for (int index = 0; index < ranked.size(); index++)
            scores.put(
                    ranked.get(index).getWaitlistEntryId(),
                    ranked.size() <= 1 ? 1 : 1 - index / (double) (ranked.size() - 1));
        List<AllocationCandidateScore> results = new ArrayList<>();
        AllocationCandidateScore winner = null;
        for (AllocationCandidateInput input : inputs) {
            boolean eligible = input.isEligible();
            String reason = input.getIneligibleReason();
            double score = scores.getOrDefault(input.getWaitlistEntryId(), 0d);
            if (eligible) {
                Double days = input.getDaysSinceLastMeetingThisLecturer();
                if (days == null) days = input.getDaysSinceLastMeetingAnyLecturer();
                double need = clamp((days == null ? 90 : days) / 90);
                double wait =
                        clamp(
                                (now.toEpochMilli() - input.getRequestedAt().toEpochMilli())
                                        / 3600000d
                                        / 168);
                if (name.equals("NEED") || name.equals("HYBRID")) {
                    double needWeight = normalized.path("needWeight").asDouble(),
                            waitWeight = normalized.path("waitTimeWeight").asDouble();
                    double fairness =
                            name.equals("HYBRID")
                                    ? normalized.path("fairnessWeight").asDouble()
                                    : 0;
                    score =
                            clamp(
                                    (needWeight * need
                                                    + waitWeight * wait
                                                    + fairness
                                                            * random(
                                                                    seed,
                                                                    input.getWaitlistEntryId()
                                                                            .toString()))
                                            / Math.max(needWeight + waitWeight + fairness, 1e-9));
                }
                if (name.equals("ROUND_ROBIN")
                        && input.getRecentAccessCount()
                                >= normalized.path("maxPerWindow").asInt()) {
                    eligible = false;
                    reason = "ROUND_ROBIN_CAP";
                }
            }
            AllocationCandidateScore row =
                    new AllocationCandidateScore(
                            input.getWaitlistEntryId(),
                            input.getStudentId(),
                            BigDecimal.valueOf(Math.round(score * 10000) / 10000d).setScale(4),
                            score,
                            "SKIPPED",
                            eligible ? "LOWER_RANK" : reason);
            results.add(row);
            // CẦN GIỮ: chọn bằng raw score; làm tròn chỉ phục vụ lưu/hiển thị, không tạo tie giả.
            if (eligible
                    && (winner == null
                            || score > winner.getRawScore()
                            || (score == winner.getRawScore()
                                    && row.getWaitlistEntryId()
                                                    .toString()
                                                    .compareTo(
                                                            winner.getWaitlistEntryId().toString())
                                            < 0))) winner = row;
        }
        if (winner != null) {
            winner.setDecision("SELECTED");
            winner.setReason("HIGHEST_RANK");
        }
        return results;
    }

    public UUID winner(List<AllocationCandidateScore> rows) {
        for (AllocationCandidateScore row : rows)
            if (row.getDecision().equals("SELECTED")) return row.getWaitlistEntryId();
        return null;
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    public double random(int seed, String salt) {
        // CẦN GIỮ: overflow int và >>> tái hiện Math.imul/unsigned shift của seededHash +
        // mulberry32 TS.
        int hash = seed;
        for (int i = 0; i < salt.length(); i++) hash = hash * 31 + salt.charAt(i);
        int a = hash + 0x6d2b79f5;
        int t = (a ^ (a >>> 15)) * (1 | a);
        t = (t + (t ^ (t >>> 7)) * (61 | t)) ^ t;
        return Integer.toUnsignedLong(t ^ (t >>> 14)) / 4294967296d;
    }
}
