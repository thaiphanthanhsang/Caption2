package eiu.officehours.infrastructure.configuration;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Nạp .env khi chạy local, biến môi trường thật luôn có ưu tiên cao hơn. CẦN GIỮ: Java Properties
 * hiểu dấu \ là escape, có thể làm hỏng đường dẫn Windows. Test không nạp .env để tránh vô tình
 * dùng database thật.
 */
public class LocalEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {
    @Override
    public int getOrder() {
        return ConfigDataEnvironmentPostProcessor.ORDER - 1;
    }

    @Override
    public void postProcessEnvironment(
            ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.getProperty("app.load-dotenv", Boolean.class, true)
                || Arrays.asList(environment.getActiveProfiles()).contains("test")) return;
        Path file = Path.of(".env");
        if (!Files.isRegularFile(file)) return;
        try {
            SystemEnvironmentPropertySource source =
                    new SystemEnvironmentPropertySource(
                            "localDotenv", parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
            if (environment
                    .getPropertySources()
                    .contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) {
                environment
                        .getPropertySources()
                        .addAfter(
                                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                                source);
            } else {
                environment.getPropertySources().addLast(source);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read the local .env file", error);
        }
    }

    static Map<String, Object> parse(List<String> lines) {
        Map<String, Object> values = new LinkedHashMap<String, Object>();
        for (String raw : lines) {
            String line = raw.replaceFirst("^\uFEFF", "").strip();
            if (line.startsWith("export ")) line = line.substring(7).strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int separator = line.indexOf('=');
            if (separator < 1) continue;
            String key = line.substring(0, separator).strip();
            if (!key.matches("[A-Za-z_][A-Za-z0-9_]*")) continue;
            String value = line.substring(separator + 1).strip();
            if (value.length() >= 2
                    && ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'")))) {
                value = value.substring(1, value.length() - 1);
            }
            values.put(key, value);
        }
        return values;
    }
}
