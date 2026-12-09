package eiu.officehours.application.mapper;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.domain.model.*;

import org.mapstruct.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AvailabilityMapper {
    @Mapping(target = "semesterId", source = "semester.id")
    @Mapping(target = "slotLengthMinutes", source = "slotMinutes")
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "meetingUrl", ignore = true)
    AvailabilityRuleResponse toRuleResponse(AvailabilityRule rule);

    @Mapping(target = "date", source = "exceptionDate")
    @Mapping(target = "meetingUrl", ignore = true)
    @Mapping(target = "reason", ignore = true)
    AvailabilityExceptionResponse toExceptionResponse(AvailabilityException exception);

    default String formatTime(LocalTime time) {
        return time.format(DateTimeFormatter.ofPattern("HH:mm"));
    }
}
