package eiu.officehours.infrastructure.configuration;

import eiu.officehours.application.port.repository.LecturerProfileRepository;
import eiu.officehours.application.port.repository.SemesterRepository;
import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.LecturerProfile;
import eiu.officehours.domain.model.Semester;
import eiu.officehours.domain.model.User;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Dữ liệu demo: chỉ chạy khi profile dev và seed-enabled=true. Mật khẩu lấy từ cấu hình. */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.dev.seed-enabled", havingValue = "true")
public class DevDataSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final LecturerProfileRepository profiles;
    private final SemesterRepository semesters;
    private final PasswordEncoder passwords;
    private final String password;

    public DevDataSeeder(
            UserRepository users,
            LecturerProfileRepository profiles,
            SemesterRepository semesters,
            PasswordEncoder passwords,
            @Value("${app.dev.seed-password:}") String password) {
        this.users = users;
        this.profiles = profiles;
        this.semesters = semesters;
        this.passwords = passwords;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (password.length() < 12)
            throw new IllegalStateException(
                    "DEV_SEED_PASSWORD must have at least 12 characters when dev seed is enabled");
        for (UserRole role : UserRole.values()) {
            String email = role.name().toLowerCase(java.util.Locale.ROOT) + "@officehours.test";
            User user = users.findByEmailIgnoreCase(email).orElse(null);
            if (user == null) {
                user =
                        User.builder()
                                .email(email)
                                .fullName("Demo " + role.name())
                                .role(role)
                                .department("Computer Science")
                                .passwordHash(passwords.encode(password))
                                .build();
                user = users.save(user);
            }
            if (role == UserRole.LECTURER && !profiles.existsById(user.getId())) {
                profiles.save(
                        LecturerProfile.builder()
                                .userId(user.getId())
                                .user(user)
                                .slug("demo-lecturer")
                                .build());
            }
        }
        if (semesters.count() == 0) {
            semesters.save(
                    Semester.builder()
                            .name("Fall 2026")
                            .startDate(LocalDate.of(2026, 8, 1))
                            .endDate(LocalDate.of(2026, 12, 31))
                            .isActive(true)
                            .build());
        }
    }
}
