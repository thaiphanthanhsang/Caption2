package eiu.officehours.application.dto.request;

import eiu.officehours.domain.enums.BookingStatus;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class BookingQuery {
    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;

    @Size(max = 150)
    private String q;

    private BookingStatus status;
    private UUID semesterId;
    private UUID lecturerId;
    private UUID studentId;
    private LocalDate from;
    private LocalDate to;
    private String sort;
}
