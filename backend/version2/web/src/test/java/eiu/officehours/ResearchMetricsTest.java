package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.service.*;
import eiu.officehours.application.validation.AllocationPolicyValidator;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.time.*;
import java.util.*;

class ResearchMetricsTest {
    final ResearchMetricsService metrics = new ResearchMetricsService();
    final ObjectMapper mapper = new ObjectMapper();
    final ResearchSimulationService simulation =
            new ResearchSimulationService(
                    new AllocationEngine(new AllocationPolicyValidator(mapper)),
                    new AllocationPolicyValidator(mapper),
                    metrics);

    @Test
    void knownGiniFixturesIncludeZeroAccessStudents() {
        assertEquals(0, metrics.gini(new double[] {}));
        assertEquals(0, metrics.gini(new double[] {0, 0}));
        assertEquals(0, metrics.gini(new double[] {5, 5, 5}));
        assertEquals(0.5, metrics.gini(new double[] {0, 1}));
        assertEquals(.25, metrics.gini(new double[] {10, 20, 30, 40}));
        assertEquals(.3, metrics.gini(new double[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10}), 1e-12);
    }

    @Test
    void sortedGiniAgreesWithIndependentPairwiseDefinition() {
        Random random = new Random(1234);
        for (int sample = 0; sample < 500; sample++) {
            double[] counts = new double[1 + random.nextInt(50)];
            double sum = 0, pairs = 0;
            for (int i = 0; i < counts.length; i++) {
                counts[i] = random.nextInt(100);
                sum += counts[i];
            }
            for (double left : counts) for (double right : counts) pairs += Math.abs(left - right);
            assertEquals(
                    sum == 0 ? 0 : pairs / (2 * counts.length * sum), metrics.gini(counts), 1e-12);
        }
    }

    @Test
    void varianceIsPopulationSecondsSquaredAndEmptyRatiosAreFinite() {
        assertEquals(91445760000d, metrics.variance(List.of(0d, 604800d)));
        assertEquals(1, metrics.positiveRatio(new double[] {0, 0}));
        assertEquals(0, metrics.percent(0, 0));
        assertEquals(0, metrics.variance(List.of()));
        assertTrue(metrics.lorenz(new double[] {0, 0}).isEmpty());
        var curve = metrics.lorenz(new double[] {0, 1});
        assertEquals(100, curve.get(curve.size() - 1).getCumulativeSlotsPct());
    }

    @Test
    void timeToFillAndRejectionComeFromActualOfferTrace() {
        UUID a = UUID.randomUUID(),
                b = UUID.randomUUID(),
                lecturer = UUID.randomUUID(),
                slot = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-05T00:00:00Z");
        var dataset =
                new SyntheticDataset(
                        ResearchSimulationService.VERSION,
                        now,
                        2,
                        1,
                        List.of(a, b),
                        List.of(
                                new SyntheticSlot(
                                        slot,
                                        lecturer,
                                        now,
                                        now.plusSeconds(3600),
                                        now.plusSeconds(5400),
                                        List.of(
                                                new SyntheticCandidate(
                                                        UUID.randomUUID(),
                                                        a,
                                                        now.minusSeconds(200),
                                                        "DECLINE",
                                                        10),
                                                new SyntheticCandidate(
                                                        UUID.randomUUID(),
                                                        b,
                                                        now.minusSeconds(100),
                                                        "ACCEPT",
                                                        20)))));
        var result = simulation.simulate(dataset, "FCFS", mapper.readTree("{}"), 42);
        assertEquals(30, result.getMetrics().getAvgTimeToFillSeconds());
        assertEquals(130, result.getMetrics().getAvgWaitTimeSeconds());
        assertEquals(50, result.getMetrics().getOfferRejectionRatePct());
        assertEquals(.5, result.getMetrics().getGiniSlotsPerStudent());
        assertEquals(2, result.getAttempts().size());
    }

    @Test
    void roundRobinRespectsActualPriorSyntheticGrants() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), lecturer = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-05T00:00:00Z");
        List<SyntheticSlot> slots = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Instant time = now.plus(Duration.ofDays(i * 7L));
            slots.add(
                    new SyntheticSlot(
                            UUID.randomUUID(),
                            lecturer,
                            time,
                            time.plusSeconds(3600),
                            time.plusSeconds(5400),
                            List.of(
                                    new SyntheticCandidate(
                                            UUID.randomUUID(),
                                            a,
                                            time.minusSeconds(100),
                                            "ACCEPT",
                                            10))));
        }
        var result =
                simulation.simulate(
                        new SyntheticDataset(
                                ResearchSimulationService.VERSION, now, 2, 1, List.of(a, b), slots),
                        "ROUND_ROBIN",
                        mapper.readTree("{}"),
                        42);
        assertEquals(1, result.getMetrics().getFilledSlots());
        assertEquals(50, result.getMetrics().getSlotUtilizationPct());
        assertEquals("NO_ELIGIBLE", result.getAttempts().get(1).getOutcome());
    }
}
