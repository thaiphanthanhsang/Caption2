package eiu.officehours.application.port;

import java.lang.annotation.*;

/**
 * CẦN GIỮ: Infrastructure thực thi transaction, kể cả MANDATORY và commit khi token bị dùng lại.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface UnitOfWork {
    boolean readOnly() default false;

    Propagation propagation() default Propagation.REQUIRED;

    Isolation isolation() default Isolation.DEFAULT;

    Class<? extends Throwable>[] noRollbackFor() default {};

    enum Propagation {
        REQUIRED,
        MANDATORY,
        REQUIRES_NEW
    }

    enum Isolation {
        DEFAULT,
        REPEATABLE_READ
    }
}
