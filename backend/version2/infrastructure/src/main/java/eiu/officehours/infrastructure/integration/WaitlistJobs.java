package eiu.officehours.infrastructure.integration;

import eiu.officehours.application.service.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        prefix = "app.waitlist",
        name = "jobs-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class WaitlistJobs {
    private final WaitlistService service;

    @Scheduled(
            fixedDelayString = "${app.waitlist.delay-ms:5000}",
            initialDelayString = "${app.waitlist.delay-ms:5000}")
    public void process() {
        // CẦN GIỮ: mỗi item đi qua service proxy để có transaction riêng. Lỗi một item
        // không chặn cả batch; DB vẫn giữ trạng thái để lần chạy sau tiếp tục.
        for (UUID id : service.expiryCandidates()) {
            try {
                service.expireDue(id);
            } catch (RuntimeException failure) {
                log.warn("Waitlist expiry {} failed: {}", id, failure.getClass().getSimpleName());
            }
        }
        for (UUID id : service.offerCandidates()) {
            try {
                service.offerNextSystem(id);
            } catch (RuntimeException failure) {
                log.warn("Waitlist dispatch {} failed: {}", id, failure.getClass().getSimpleName());
            }
        }
    }
}
