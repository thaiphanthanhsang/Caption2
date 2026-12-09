package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.LecturerProfileRepository;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.text.Normalizer;
import java.util.Locale;

/** Hồ sơ giới thiệu chỉ dành cho giảng viên, tách khỏi thông tin đăng nhập User. */
@RequiredArgsConstructor
public class LecturerProfileService {
    private final LecturerProfileRepository lecturerProfileRepository;

    public void createProfileIfMissing(User user) {
        if (lecturerProfileRepository.existsById(user.getId())) {
            return;
        }
        // Bỏ dấu và ký tự đặc biệt để tạo slug; UUID phía sau chống trùng tên giảng viên.
        String slugPrefix =
                Normalizer.normalize(user.getFullName(), Normalizer.Form.NFD)
                        .replaceAll("\\p{M}+", "")
                        .toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "");
        if (slugPrefix.isBlank()) {
            slugPrefix = "lecturer";
        }
        slugPrefix = slugPrefix.substring(0, Math.min(42, slugPrefix.length()));
        LecturerProfile profile =
                LecturerProfile.builder()
                        .userId(user.getId())
                        .user(user)
                        .slug(slugPrefix + "-" + user.getId())
                        .build();
        lecturerProfileRepository.save(profile);
    }

    public void deleteProfileIfExists(User user) {
        lecturerProfileRepository
                .findById(user.getId())
                .ifPresent(lecturerProfileRepository::delete);
    }
}
