package eiu.officehours.domain.error;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.domain.error.categories.AuthError;
import eiu.officehours.domain.error.categories.BookingError;
import eiu.officehours.domain.error.categories.SlotError;
import eiu.officehours.domain.error.categories.ValidationError;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.util.*;

class ErrorContractTest {
    @Test
    void everyCategoryHasGloballyUniqueNumericCodesAndKeys() throws Exception {
        var codes = new HashSet<Integer>();
        var keys = new HashSet<String>();
        var resources =
                new PathMatchingResourcePatternResolver()
                        .getResources(
                                "classpath*:eiu/officehours/domain/error/categories/*Error.class");
        assertTrue(resources.length >= 20);
        for (var resource : resources) {
            String name = resource.getFilename().replace(".class", "");
            Class<?> type = Class.forName("eiu.officehours.domain.error.categories." + name);
            for (Object value : type.getEnumConstants()) {
                ErrorCode error = (ErrorCode) value;
                assertTrue(
                        codes.add(error.getCode()), "Duplicate numeric code: " + error.getCode());
                assertTrue(keys.add(error.getError()), "Duplicate key: " + error.getError());
            }
        }
        assertEquals(3001, AuthError.UNAUTHENTICATED.getCode());
    }

    @Test
    void aggregationPreservesOneErrorStatusAndCombinesIndependentErrors() {
        var first =
                new AppException(
                        BookingError.SLOT_ALREADY_CONFIRMED, Map.of("waitlistAvailable", true));
        var single = new BusinessValidationException(List.of(first));
        assertSame(BookingError.SLOT_ALREADY_CONFIRMED, single.getErrorCode());
        assertEquals(first.getDetails(), single.getDetails());
        var multiple =
                new BusinessValidationException(
                        List.of(first, new AppException(SlotError.SLOT_UNAVAILABLE)));
        assertSame(ValidationError.MULTIPLE_ERRORS, multiple.getErrorCode());
        assertEquals(2, ((List<?>) multiple.getDetails().get("errors")).size());
    }
}
