package eiu.officehours.application.mapper;

import eiu.officehours.application.dto.response.*;
import eiu.officehours.domain.model.*;

import org.mapstruct.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Đổi tên field theo UI; không dùng mapper để ghi đè owner/semester từ client. */
@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ScheduleMapper {
    SemesterResponse toSemesterResponse(Semester semester);

    @Mapping(target = "date", source = "dateLabel")
    @Mapping(target = "group", source = "groupCode")
    @Mapping(target = "source", expression = "java(apiSource(entry.getSource()))")
    ScheduleBlockResponse toScheduleBlockResponse(ScheduleEntry entry);

    @Mapping(target = "date", source = "dateLabel")
    @Mapping(target = "group", source = "groupCode")
    @Mapping(target = "source", expression = "java(apiSource(entry.getSource()))")
    @Mapping(target = "ownerId", source = "user.id")
    @Mapping(target = "ownerName", source = "user.fullName")
    @Mapping(target = "ownerRole", source = "user.role")
    AdminScheduleEntryResponse toAdminScheduleEntryResponse(ScheduleEntry entry);

    default String formatTime(LocalTime time) {
        return time.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    @Named("apiSource")
    default String apiSource(String source) {
        if ("AAO_IMPORT".equals(source)) return "IMPORTED";
        return source;
    }
}
