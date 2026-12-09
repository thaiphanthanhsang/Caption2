package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.AdminUserUpdateRequest;
import eiu.officehours.application.dto.request.ChangePasswordRequest;
import eiu.officehours.application.dto.request.UserUpdateRequest;
import eiu.officehours.application.dto.response.AdminUserResponse;
import eiu.officehours.application.dto.response.PageResponse;
import eiu.officehours.application.dto.response.UserProfileResponse;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.AuthService;
import eiu.officehours.application.service.UserService;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Admin API kiểm role ở controller; service kiểm lại sau khi khóa dữ liệu. */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final AuthService authService;

    @GetMapping("/me")
    public UserProfileResponse me(@AuthenticatedIdentity AccessIdentity jwt) {
        return userService.getMyProfile(jwt);
    }

    @PatchMapping("/me")
    public UserProfileResponse updateMe(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody UserUpdateRequest patch) {
        return userService.updateMyProfile(jwt, patch);
    }

    @PostMapping("/me/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(jwt, request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AdminUserResponse> list(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) @Size(max = 100) String department,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable) {
        return userService.getUsers(
                q,
                role,
                department,
                active,
                eiu.officehours.infrastructure.persistence.Paging.from(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserResponse detail(@PathVariable UUID id) {
        return userService.getUserById(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminUserResponse update(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AdminUserUpdateRequest patch) {
        return userService.updateUser(jwt, id, patch);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        userService.deactivateUser(jwt, id);
    }
}
