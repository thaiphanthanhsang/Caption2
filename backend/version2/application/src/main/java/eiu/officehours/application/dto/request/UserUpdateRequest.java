package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.*;

import jakarta.validation.constraints.*;

import lombok.Getter;

import java.util.Map;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
public class UserUpdateRequest {
    @Size(min = 1, max = 150)
    @Pattern(regexp = "(?s).*\\S.*")
    private String fullName;

    @Size(max = 100)
    private String department;

    @JsonIgnore private boolean departmentPresent;

    @Size(max = 4)
    private Map<
                    @Pattern(regexp = "bookingConfirmed|bookingDeclined|waitlistOffer|reminders")
                    String,
                    @NotNull Boolean>
            notificationPrefs;

    // Không dùng @Setter chung: fullName:null phải bị từ chối, khác với thiếu field.
    @JsonSetter(nulls = Nulls.FAIL)
    public void setFullName(String value) {
        fullName = value;
    }

    // PATCH: thiếu department -> giữ nguyên; department:null -> xóa khoa.
    // Vì cả hai đều có giá trị Java null, cần thêm cờ departmentPresent.
    @JsonSetter
    public void setDepartment(String value) {
        department = value;
        departmentPresent = true;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setNotificationPrefs(Map<String, Boolean> value) {
        notificationPrefs = value;
    }
}
