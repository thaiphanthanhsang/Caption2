package eiu.officehours.domain.enums;

/** Tập giá trị cố định dùng trong nghiệp vụ; tên enum cũng được dùng trong JSON. */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    DECLINED,
    CANCELLED,
    COMPLETED,
    NO_SHOW
}
