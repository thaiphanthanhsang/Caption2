package eiu.officehours.infrastructure.configuration;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.settings.*;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.List;

class LocalEnvironmentPostProcessorTest {
    @Test
    void readsDotenvWithoutInterpretingWindowsPathsAsUnicodeEscapes() {
        var values =
                LocalEnvironmentPostProcessor.parse(
                        List.of(
                                "# comment",
                                "export KEY='literal=value'",
                                "FILE_UPLOAD_DIR=C:\\Users\\example\\uploads",
                                "EMPTY=",
                                "QUOTED=\"space value\""));
        assertEquals("C:\\Users\\example\\uploads", values.get("FILE_UPLOAD_DIR"));
        assertEquals("literal=value", values.get("KEY"));
        assertEquals("", values.get("EMPTY"));
        assertEquals("space value", values.get("QUOTED"));
        var source =
                new SystemEnvironmentPropertySource(
                        "testDotenv",
                        LocalEnvironmentPostProcessor.parse(List.of("SPRING_PROFILES_ACTIVE=dev")));
        assertEquals("dev", source.getProperty("spring.profiles.active"));
    }
}
