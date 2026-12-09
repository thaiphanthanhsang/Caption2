package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.*;

import eiu.officehours.domain.enums.UserRole;

import jakarta.validation.constraints.Size;

import lombok.Getter;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
public class AdminUserUpdateRequest {
    private UserRole role;

    @Size(max = 100)
    private String department;

    @JsonIgnore private boolean departmentPresent;

    @JsonSetter(nulls = Nulls.FAIL)
    public void setRole(UserRole value) {
        role = value;
    }

    // Cùng quy tắc PATCH với UserUpdateRequest: null là xóa, thiếu field là giữ nguyên.
    @JsonSetter
    public void setDepartment(String value) {
        department = value;
        departmentPresent = true;
    }
}
