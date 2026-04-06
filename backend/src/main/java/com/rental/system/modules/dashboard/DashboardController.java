package com.rental.system.modules.dashboard;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.dashboard.dto.DashboardOverviewResponse;
import com.rental.system.modules.dashboard.service.DashboardService;
import com.rental.system.modules.lease.dto.LeaseItemResponse;
import com.rental.system.modules.receivable.dto.ReceivableItemResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewResponse> overview() {
        return ApiResponse.success(dashboardService.overview());
    }

    @GetMapping("/overdue-receivables")
    public ApiResponse<List<ReceivableItemResponse>> overdueReceivables() {
        return ApiResponse.success(dashboardService.overdueReceivables());
    }

    @GetMapping("/expiring-leases")
    public ApiResponse<List<LeaseItemResponse>> expiringLeases(@RequestParam(required = false) Integer days) {
        return ApiResponse.success(dashboardService.expiringLeases(days));
    }
}
