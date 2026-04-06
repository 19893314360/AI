package com.rental.system.modules.lease;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.lease.dto.TenantCurrentLeaseResponse;
import com.rental.system.modules.lease.service.LeaseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant/my/lease")
public class TenantLeaseController {

    private final LeaseService leaseService;

    public TenantLeaseController(LeaseService leaseService) {
        this.leaseService = leaseService;
    }

    @GetMapping
    public ApiResponse<TenantCurrentLeaseResponse> detail() {
        return ApiResponse.success(leaseService.getCurrentTenantLease());
    }
}
