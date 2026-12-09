package eiu.officehours.application.service;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;

import java.util.*;

public class ResearchMetricsService {
    public double gini(double[] values) {
        if (values.length == 0) return 0;
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double total = 0, weighted = 0;
        for (int i = 0; i < sorted.length; i++) {
            if (!Double.isFinite(sorted[i]) || sorted[i] < 0)
                throw new IllegalArgumentException("Nonnegative finite counts required");
            total += sorted[i];
            weighted += (2d * (i + 1) - sorted.length - 1) * sorted[i];
        }
        return total == 0 ? 0 : Math.max(0, Math.min(1, weighted / (sorted.length * total)));
    }

    public double mean(List<Double> values) {
        double sum = 0;
        for (double value : values) sum += value;
        return values.isEmpty() ? 0 : sum / values.size();
    }

    public double variance(List<Double> values) {
        double mean = mean(values), sum = 0;
        for (double value : values) sum += (value - mean) * (value - mean);
        return values.isEmpty() ? 0 : sum / values.size();
    }

    public double positiveRatio(double[] values) {
        double min = Double.POSITIVE_INFINITY, max = 0;
        for (double value : values)
            if (value > 0) {
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
        return max == 0 ? 1 : max / min;
    }

    public double percent(long numerator, long denominator) {
        return denominator == 0 ? 0 : 100d * numerator / denominator;
    }

    public double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }

    public List<LorenzPointResponse> lorenz(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double total = 0;
        for (double value : sorted) total += value;
        if (total == 0 || sorted.length == 0) return List.of();
        List<LorenzPointResponse> result = new ArrayList<>();
        result.add(new LorenzPointResponse(0, 0));
        double accumulated = 0;
        for (int i = 0; i < sorted.length; i++) {
            accumulated += sorted[i];
            result.add(
                    new LorenzPointResponse(
                            100d * (i + 1) / sorted.length, 100d * accumulated / total));
        }
        return result;
    }
}
