package eiu.officehours.application.port;

/** Infrastructure đổi lỗi unique constraint thành lỗi trung lập công nghệ. */
public class DuplicateValue extends RuntimeException {
    public DuplicateValue(Throwable cause) {
        super(cause);
    }
}
