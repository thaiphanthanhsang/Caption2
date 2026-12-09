package eiu.officehours.application.validation;

import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import java.net.URI;
import java.time.*;
import java.time.temporal.ChronoUnit;

public class AvailabilityValidator {
    public void validateRule(AvailabilityRule rule) {
        validateTime(rule.getStartTime(), rule.getEndTime());
        long minutes = Duration.between(rule.getStartTime(), rule.getEndTime()).toMinutes();
        if (rule.getSlotMinutes() < 1 || rule.getSlotMinutes() > minutes) {
            throw new AppException(AvailabilityRuleError.INVALID_SLOT_LENGTH);
        }
        Semester semester = rule.getSemester();
        LocalDate last = rule.getEffectiveTo();
        if (last == null) last = semester.getEndDate();
        if (rule.getEffectiveFrom().isBefore(semester.getStartDate())
                || last.isAfter(semester.getEndDate())
                || last.isBefore(rule.getEffectiveFrom())) {
            throw new AppException(AvailabilityRuleError.RULE_OUTSIDE_SEMESTER);
        }
        // CẦN GIỮ: chặn nhập nhầm hàng nghìn năm làm vòng lặp sinh slot chạy không giới hạn.
        if (ChronoUnit.DAYS.between(rule.getEffectiveFrom(), last) > 730) {
            throw new AppException(AvailabilityRuleError.AVAILABILITY_LIMIT_EXCEEDED);
        }
        validateMeetingUrl(rule.getMeetingUrl());
    }

    public void validateTime(LocalTime start, LocalTime end) {
        if (!end.isAfter(start))
            throw new AppException(AvailabilityRuleError.INVALID_AVAILABILITY_RANGE);
    }

    public void validateMeetingUrl(String value) {
        if (value == null) return;
        try {
            URI uri = URI.create(value);
            if (value.length() <= 500
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getPort() == -1 || (uri.getPort() > 0 && uri.getPort() <= 65535)))
                return;
        } catch (IllegalArgumentException ignored) {
        }
        throw new AppException(AvailabilityRuleError.INVALID_MEETING_URL);
    }
}
