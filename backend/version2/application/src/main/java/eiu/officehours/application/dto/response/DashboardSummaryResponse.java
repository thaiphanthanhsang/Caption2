package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private int activeUsers;
    private int bookingsThisWeek;
    private int pendingBookings;
    private int confirmedBookings;
    private int completedBookings;
    private int waitlistEntries;
    private int unreadNotifications;
    private double utilizationPct;
}
