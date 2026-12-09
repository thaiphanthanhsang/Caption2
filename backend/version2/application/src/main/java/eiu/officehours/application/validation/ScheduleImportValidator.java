package eiu.officehours.application.validation;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.ValidationItem;
import eiu.officehours.domain.enums.ImportMode;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.ScheduleImportError;

import tools.jackson.databind.JsonNode;

import java.time.*;
import java.time.format.*;
import java.util.*;

/**
 * Kiểm toàn batch trước khi service xóa/lưu bất kỳ dòng nào. JsonNode giúp phân biệt date bị thiếu
 * với date:null và gom cả lỗi sai kiểu của nhiều row, thay vì dừng ở row đầu. Không parse PDF ở
 * server.
 */
public class ScheduleImportValidator {
    private static final Map<String, Integer> DAYS =
            Map.of(
                    "Thứ 2",
                    1,
                    "Thứ 3",
                    2,
                    "Thứ 4",
                    3,
                    "Thứ 5",
                    4,
                    "Thứ 6",
                    5,
                    "Thứ 7",
                    6,
                    "Chủ Nhật",
                    7);
    private static final Set<String> BATCH_FIELDS =
            Set.of("semesterId", "mode", "sourceFiles", "rows");
    private static final Set<String> ROW_FIELDS =
            Set.of(
                    "day",
                    "date",
                    "startTime",
                    "endTime",
                    "subjectCode",
                    "subjectName",
                    "group",
                    "room",
                    "lecturerName");
    private static final DateTimeFormatter LABEL_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public ScheduleBatchRequest validate(JsonNode body) {
        List<ValidationItem> errors = new ArrayList<>();
        if (body == null || !body.isObject()) {
            addError(errors, null, "body", "Expected a JSON object.");
            reject(errors);
        }
        validateKnownFields(body, BATCH_FIELDS, null, errors);
        UUID semesterId = null;
        JsonNode semester = body.get("semesterId");
        if (semester != null && semester.isString()) {
            try {
                String value = semester.asString();
                semesterId = UUID.fromString(value);
                if (!semesterId.toString().equalsIgnoreCase(value)) semesterId = null;
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (semesterId == null)
            addError(errors, null, "semesterId", "An existing semester UUID is required.");

        ImportMode mode = null;
        if (body.has("mode") && body.get("mode").isString()) {
            try {
                mode = ImportMode.valueOf(body.get("mode").asString());
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (mode == null) addError(errors, null, "mode", "Expected REPLACE or MERGE.");

        List<String> sourceFiles = new ArrayList<>();
        JsonNode files = body.get("sourceFiles");
        if (files == null || !files.isArray() || files.size() > 20) {
            addError(errors, null, "sourceFiles", "Expected an array of at most 20 filenames.");
        } else {
            for (int index = 0; index < files.size(); index++) {
                JsonNode file = files.get(index);
                if (!file.isString()
                        || file.asString().length() > 255
                        || file.asString().indexOf(0) >= 0) {
                    addError(
                            errors,
                            null,
                            "sourceFiles[" + index + "]",
                            "Expected a filename up to 255 characters.");
                } else {
                    sourceFiles.add(file.asString());
                }
            }
        }

        List<TimetableRowRequest> rows = new ArrayList<>();
        JsonNode inputRows = body.get("rows");
        if (inputRows == null
                || !inputRows.isArray()
                || inputRows.isEmpty()
                || inputRows.size() > 2000) {
            addError(errors, null, "rows", "Expected between 1 and 2000 rows.");
        } else {
            for (int index = 0; index < inputRows.size(); index++) {
                TimetableRowRequest row = validateRow(inputRows.get(index), index, errors);
                if (row != null) rows.add(row);
            }
        }
        if (!errors.isEmpty()) reject(errors);
        return new ScheduleBatchRequest(semesterId, mode, sourceFiles, rows);
    }

    public int dayOfWeek(String day) {
        return DAYS.get(day);
    }

    private TimetableRowRequest validateRow(JsonNode row, int index, List<ValidationItem> errors) {
        if (!row.isObject()) {
            addError(errors, index, "row", "Expected a row object.");
            return null;
        }
        validateKnownFields(row, ROW_FIELDS, index, errors);
        int previousErrors = errors.size();
        String day = text(row, "day", 20, index, errors);
        if (day != null && !DAYS.containsKey(day)) {
            addError(errors, index, "day", "Expected Thứ 2 through Thứ 7, or Chủ Nhật.");
        }
        String startTime = text(row, "startTime", 5, index, errors);
        String endTime = text(row, "endTime", 5, index, errors);
        boolean validStart = validTime(startTime);
        boolean validEnd = validTime(endTime);
        if (!validStart) addError(errors, index, "startTime", "Expected HH:mm in 24-hour time.");
        if (!validEnd) addError(errors, index, "endTime", "Expected HH:mm in 24-hour time.");
        if (validStart
                && validEnd
                && !LocalTime.parse(endTime).isAfter(LocalTime.parse(startTime))) {
            addError(errors, index, "endTime", "End time must be after start time.");
        }
        String date = null;
        JsonNode dateValue = row.get("date");
        if (dateValue == null || (!dateValue.isNull() && !dateValue.isString())) {
            addError(errors, index, "date", "Required: null, dd/MM or dd/MM/yyyy.");
        } else if (!dateValue.isNull()) {
            date = dateValue.asString();
            if (!validDate(date))
                addError(errors, index, "date", "Expected a valid dd/MM or dd/MM/yyyy date.");
        }
        String subjectCode = text(row, "subjectCode", 30, index, errors);
        String subjectName = text(row, "subjectName", 150, index, errors);
        String group = text(row, "group", 20, index, errors);
        String room = text(row, "room", 100, index, errors);
        String lecturer = text(row, "lecturerName", 150, index, errors);
        if (previousErrors != errors.size()) return null;
        return new TimetableRowRequest(
                day, date, startTime, endTime, subjectCode, subjectName, group, room, lecturer);
    }

    private String text(
            JsonNode row, String field, int maximum, int index, List<ValidationItem> errors) {
        JsonNode value = row.get(field);
        if (value == null
                || !value.isString()
                || value.asString().length() > maximum
                || value.asString().indexOf(0) >= 0) {
            addError(
                    errors, index, field, "Required string of at most " + maximum + " characters.");
            return null;
        }
        return value.asString().strip();
    }

    private boolean validTime(String time) {
        return time != null && time.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]");
    }

    private boolean validDate(String date) {
        if (date.length() > 20) return false;
        try {
            if (date.matches("[0-9]{2}/[0-9]{2}")) {
                MonthDay.parse(date, DateTimeFormatter.ofPattern("dd/MM"));
                return true;
            }
            if (date.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
                LocalDate.parse(date, LABEL_DATE);
                return true;
            }
        } catch (DateTimeException ignored) {
        }
        return false;
    }

    private void validateKnownFields(
            JsonNode node, Set<String> allowed, Integer rowIndex, List<ValidationItem> errors) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) addError(errors, rowIndex, name, "Unknown field.");
        }
    }

    private void addError(List<ValidationItem> errors, Integer row, String field, String message) {
        errors.add(
                new ValidationItem(
                        field,
                        ScheduleImportError.INVALID_TIMETABLE_ROW.getCode(),
                        ScheduleImportError.INVALID_TIMETABLE_ROW.getError(),
                        message,
                        row));
    }

    private void reject(List<ValidationItem> errors) {
        throw new AppException(ScheduleImportError.INVALID_TIMETABLE_ROW, Map.of("errors", errors));
    }
}
