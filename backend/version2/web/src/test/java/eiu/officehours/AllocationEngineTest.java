package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.service.AllocationEngine;
import eiu.officehours.application.validation.AllocationPolicyValidator;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.time.*;
import java.util.*;

class AllocationEngineTest {
    final ObjectMapper mapper = new ObjectMapper();
    final AllocationEngine engine = new AllocationEngine(new AllocationPolicyValidator(mapper));
    final Instant now = Instant.parse("2026-10-26T00:00:00Z");

    AllocationCandidateInput input(int id, int hours, Double days, int access) {
        UUID uuid = UUID.fromString("00000000-0000-0000-0000-" + String.format("%012d", id));
        return new AllocationCandidateInput(
                uuid,
                uuid,
                "Student",
                "test@example.test",
                now.minusSeconds(hours * 3600L),
                days,
                null,
                access,
                true,
                null);
    }

    List<AllocationCandidateScore> evaluate(
            String policy, String config, List<AllocationCandidateInput> inputs) {
        return engine.evaluate(policy, mapper.readTree(config), 1337, now, inputs);
    }

    @Test
    void fcfsKnownVectorAndUuidTie() {
        var a = input(1, 2, 5d, 0);
        var b = input(2, 5, 80d, 0);
        var c = input(3, 1, 20d, 0);
        var result = evaluate("FCFS", "{}", List.of(a, b, c));
        assertEquals(b.getWaitlistEntryId(), engine.winner(result));
        assertEquals(0.5, result.get(0).getComputedScore().doubleValue());
        assertEquals(1, result.get(1).getComputedScore().doubleValue());
        assertEquals(0, result.get(2).getComputedScore().doubleValue());
        b.setRequestedAt(a.getRequestedAt());
        assertEquals(a.getWaitlistEntryId(), engine.winner(evaluate("FCFS", "{}", List.of(b, a))));
    }

    @Test
    void needDefaultAndAnyLecturerFallbackAreRealInputs() {
        var a = input(1, 2, 5d, 0);
        var b = input(2, 5, 80d, 0);
        var c = input(3, 1, 20d, 0);
        var result = evaluate("NEED", "{}", List.of(a, b, c));
        assertEquals(b.getWaitlistEntryId(), engine.winner(result));
        assertEquals(0.8889, result.get(1).getComputedScore().doubleValue());
        a.setDaysSinceLastMeetingThisLecturer(null);
        a.setDaysSinceLastMeetingAnyLecturer(90d);
        assertEquals(
                a.getWaitlistEntryId(), engine.winner(evaluate("NEED", "{}", List.of(a, b, c))));
    }

    @Test
    void roundRobinGateDoesNotFallBackWhenAllAreCapped() {
        var a = input(1, 24, null, 1);
        var b = input(2, 2, null, 0);
        assertEquals(
                b.getWaitlistEntryId(),
                engine.winner(evaluate("ROUND_ROBIN", "{}", List.of(a, b))));
        b.setRecentAccessCount(1);
        assertNull(engine.winner(evaluate("ROUND_ROBIN", "{}", List.of(a, b))));
    }

    @Test
    void hybridIsStableUnderPermutationAndRoundsOnlyAfterSelection() {
        var a = input(1, 10, 10d, 0);
        var b = input(2, 11, 10d, 0);
        var c = input(3, 12, 10d, 0);
        var first = evaluate("HYBRID", "{}", List.of(a, b, c));
        var second = evaluate("HYBRID", "{}", List.of(c, a, b));
        assertEquals(engine.winner(first), engine.winner(second));
        for (var row : first)
            for (var other : second)
                if (row.getWaitlistEntryId().equals(other.getWaitlistEntryId())) {
                    assertEquals(row.getRawScore(), other.getRawScore());
                    assertEquals(row.getComputedScore(), other.getComputedScore());
                }
    }

    @Test
    void prngMatchesKnownMulberry32FirstDrawAndUtf16Hash() {
        assertEquals(0.6270739405881613, engine.random(1, ""), 0d);
        assertEquals(
                engine.random(1337, "00000000-0000-0000-0000-000000000001"),
                engine.random(1337, "00000000-0000-0000-0000-000000000001"));
        assertNotEquals(engine.random(1337, "1"), engine.random(1337, "2"));
    }

    @Test
    void tinyWeightsUseTheSameDefensiveDenominatorAsTypeScript() {
        var rows =
                evaluate("NEED", "{\"needWeight\":0.000000000001}", List.of(input(1, 1, 90d, 0)));
        assertEquals(0.001, rows.get(0).getRawScore(), 1e-15);
    }

    @Test
    void sharedUuidVectorsMatchAllFourPoliciesAndPerCandidateRandomDraws() throws Exception {
        try (var stream = getClass().getResourceAsStream("/allocation-vectors.json")) {
            assertNotNull(stream);
            var fixture = mapper.readTree(stream);
            List<AllocationCandidateInput> inputs = new ArrayList<>();
            for (var candidate : fixture.get("candidates"))
                inputs.add(mapper.treeToValue(candidate, AllocationCandidateInput.class));
            for (String name : List.of("FCFS", "NEED", "ROUND_ROBIN", "HYBRID")) {
                var rows =
                        engine.evaluate(
                                name,
                                mapper.readTree("{}"),
                                fixture.get("seed").asInt(),
                                Instant.parse(fixture.get("now").asString()),
                                inputs);
                assertEquals(
                        fixture.get("expected").get(name).get("winner").asString(),
                        engine.winner(rows).toString());
                for (int i = 0; i < rows.size(); i++)
                    assertEquals(
                            fixture.get("expected").get(name).get("scores").get(i).asDouble(),
                            rows.get(i).getComputedScore().doubleValue());
            }
            for (var input : inputs)
                assertEquals(
                        fixture.get("randomDraws")
                                .get(input.getWaitlistEntryId().toString())
                                .asDouble(),
                        engine.random(1337, input.getWaitlistEntryId().toString()),
                        0d);
        }
    }

    @Test
    void clampsExtremeSignalsAndSkipsBusinessIneligibleCandidate() {
        var a = input(1, 1000, 500d, 0);
        var b = input(2, -1, -50d, 0);
        var c = input(3, 1000, null, 0);
        c.setEligible(false);
        c.setIneligibleReason("CURRENT_ELIGIBILITY");
        for (String name : List.of("FCFS", "NEED", "ROUND_ROBIN", "HYBRID")) {
            var rows = evaluate(name, "{}", List.of(a, b, c));
            assertNotEquals(c.getWaitlistEntryId(), engine.winner(rows));
            for (var row : rows) assertTrue(row.getRawScore() >= 0 && row.getRawScore() <= 1);
            assertTrue(evaluate(name, "{}", List.of()).isEmpty());
        }
    }
}
