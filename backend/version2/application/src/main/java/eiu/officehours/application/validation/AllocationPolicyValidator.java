package eiu.officehours.application.validation;

import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.AllocationPolicyError;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.*;
import tools.jackson.databind.node.ObjectNode;

import java.util.*;

@RequiredArgsConstructor
public class AllocationPolicyValidator {
    private final ObjectMapper mapper;

    public ObjectNode normalize(String name, JsonNode config) {
        if (name == null
                || !Set.of("FCFS", "NEED", "ROUND_ROBIN", "HYBRID").contains(name)
                || config == null
                || !config.isObject()) throw invalid();
        Set<String> allowed =
                switch (name) {
                    case "NEED" -> Set.of("needWeight", "waitTimeWeight");
                    case "HYBRID" -> Set.of("needWeight", "waitTimeWeight", "fairnessWeight");
                    case "ROUND_ROBIN" -> Set.of("maxPerWindow", "windowDays");
                    default -> Set.of();
                };
        for (String key : config.propertyNames()) if (!allowed.contains(key)) throw invalid();
        ObjectNode result = mapper.createObjectNode();
        if (name.equals("NEED") || name.equals("HYBRID")) {
            double need = number(config, "needWeight", name.equals("NEED") ? 1 : 0.5);
            double wait = number(config, "waitTimeWeight", name.equals("NEED") ? 0 : 0.3);
            double fairness = name.equals("HYBRID") ? number(config, "fairnessWeight", 0.2) : 0;
            if (need + wait + fairness <= 0) throw invalid();
            result.put("needWeight", need);
            result.put("waitTimeWeight", wait);
            if (name.equals("HYBRID")) result.put("fairnessWeight", fairness);
        }
        if (name.equals("ROUND_ROBIN")) {
            result.put("maxPerWindow", integer(config, "maxPerWindow", 1, 100));
            result.put("windowDays", integer(config, "windowDays", 30, 365));
        }
        return result;
    }

    private double number(JsonNode config, String key, double fallback) {
        JsonNode value = config.get(key);
        if (value == null) return fallback;
        if (!value.isNumber()) throw invalid();
        double number = value.asDouble();
        if (!Double.isFinite(number) || number < 0 || number > 100) throw invalid();
        return number;
    }

    private int integer(JsonNode config, String key, int fallback, int max) {
        JsonNode value = config.get(key);
        if (value == null) return fallback;
        if (!value.isIntegralNumber()
                || !value.canConvertToInt()
                || value.asInt() < 1
                || value.asInt() > max) throw invalid();
        return value.asInt();
    }

    private AppException invalid() {
        return new AppException(AllocationPolicyError.INVALID_POLICY_CONFIG);
    }
}
