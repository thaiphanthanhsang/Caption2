package eiu.officehours.domain.error;


/** Hợp đồng chung cho các enum trong categories; mỗi entity có file lỗi riêng. */
public interface ErrorCode {
    int getCode();

    String getError();

    String getMessage();

    FailureKind getKind();
}
