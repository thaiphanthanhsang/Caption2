package eiu.officehours.application.dto.request;

import eiu.officehours.domain.enums.*;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Query GET dùng chung; không chứa entity hay thông tin của sinh viên khác. */
@Getter
@Setter
public class DiscoveryQuery {
    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;

    @Size(max = 150)
    private String q;

    @Size(max = 150)
    private String department;

    @Min(1)
    @Max(7)
    private Integer dayOfWeek;

    private boolean availableOnly = true;
    private boolean includeWaitlist;
    private UUID semesterId;
    private UUID lecturerId;
    private String week;
    private LocalDate from;
    private LocalDate to;
    private SlotStatus status;
    private String sort;
    private SuggestionCategory category = SuggestionCategory.ALL;
}
