package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.AnalyticsQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.AnalyticsService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService service;

    @GetMapping("/admin/analytics/advisor-load")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdvisorLoadResponse> load(@Valid @ModelAttribute AnalyticsQuery query) {
        return service.advisorLoad(query);
    }

    @GetMapping("/admin/analytics/no-show-rate")
    @PreAuthorize("hasRole('ADMIN')")
    public NoShowReportResponse noShow(@Valid @ModelAttribute AnalyticsQuery query) {
        return service.noShow(query);
    }

    @GetMapping("/admin/analytics/equity")
    @PreAuthorize("hasRole('ADMIN')")
    public EquityReportResponse equity(@Valid @ModelAttribute AnalyticsQuery query) {
        return service.equity(query);
    }

    @GetMapping("/admin/analytics/policy-comparison")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PolicyComparisonResponse> comparison(@Valid @ModelAttribute AnalyticsQuery query) {
        return service.comparison(query);
    }

    @GetMapping("/users/me/dashboard-summary")
    public DashboardSummaryResponse summary(@AuthenticatedIdentity AccessIdentity jwt) {
        return service.dashboard(jwt);
    }
}
