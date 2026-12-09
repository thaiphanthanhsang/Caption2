package eiu.officehours.architecture;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.service.BookingService;
import eiu.officehours.domain.model.User;
import eiu.officehours.infrastructure.persistence.QueryCatalog;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Kiểm bytecode thật: một import vô tình ra tầng ngoài sẽ làm build thất bại. */
class ModuleBoundaryTest {
    private record Bytecode(String name, byte[] bytes) {}

    private List<Bytecode> classes(Class<?> representative) throws Exception {
        Path directory =
                Path.of(representative.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<Bytecode> result = new ArrayList<>();
        if (Files.isDirectory(directory)) {
            try (var files = Files.walk(directory)) {
                for (Path file :
                        files.filter(path -> path.toString().endsWith(".class")).toList()) {
                    result.add(new Bytecode(file.toString(), Files.readAllBytes(file)));
                }
            }
        } else {
            try (var jar = new java.util.jar.JarFile(directory.toFile())) {
                for (var entry :
                        jar.stream().filter(item -> item.getName().endsWith(".class")).toList()) {
                    try (var input = jar.getInputStream(entry)) {
                        result.add(new Bytecode(entry.getName(), input.readAllBytes()));
                    }
                }
            }
        }
        assertFalse(result.isEmpty());
        return result;
    }

    @Test
    void domainAndApplicationCannotDependOnFrameworksOrOuterModules() throws Exception {
        var forbidden =
                Pattern.compile(
                        "org/springframework/|jakarta/persistence/|org/hibernate/|java/sql/|org/postgresql/|eiu/officehours/(?:v2/)?(?:infrastructure|web)/");
        for (Class<?> module : List.of(User.class, BookingService.class)) {
            for (Bytecode file : classes(module)) {
                String bytes = new String(file.bytes(), StandardCharsets.ISO_8859_1);
                assertFalse(
                        forbidden.matcher(bytes).find(),
                        () -> "Outward dependency in " + file.name());
            }
        }
    }

    @Test
    void everyApplicationDataOperationIsResolvedByTheInfrastructureCatalog() throws Exception {
        var operation = Pattern.compile("[A-Za-z]+Service\\.[A-Za-z]+\\.[0-9]+");
        Set<String> operations = new HashSet<>();
        for (Bytecode file : classes(BookingService.class)) {
            var matcher = operation.matcher(new String(file.bytes(), StandardCharsets.ISO_8859_1));
            while (matcher.find()) operations.add(matcher.group());
        }
        assertTrue(operations.size() >= 70, "Query boundary must cover all migrated operations");
        for (String name : operations) assertFalse(QueryCatalog.sql(name).isBlank(), name);
    }
}
