package com.example.finventory.web;

import com.example.finventory.service.AnalyticsService;
import com.example.finventory.web.dto.DashboardSummaryDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AnalyticsController
 *
 * <p><b>Responsibility:</b> the single endpoint the dashboard polls/loads
 * from. Both roles can view analytics.</p>
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public DashboardSummaryDto dashboard() {
        return analyticsService.buildDashboardSummary();
    }
}
