package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.settings.JwtProperties;

import lombok.RequiredArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * CẦN GIỮ: HMAC domain riêng tái tạo cùng token qua restart; DB chỉ lưu UUID và hash. Không thay
 * bằng hash(UUID) công khai. Secret phải ổn định; rotate key hủy job reset cũ.
 */
@RequiredArgsConstructor
public class ResetTokenDerivationService {
    private final JwtProperties properties;

    public String derive(UUID resetId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(
                    new SecretKeySpec(
                            properties.getSecretKey().getBytes(StandardCharsets.UTF_8),
                            "HmacSHA256"));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(
                            mac.doFinal(
                                    ("officehours:password-reset:v1:" + resetId)
                                            .getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Reset token derivation unavailable", exception);
        }
    }
}
