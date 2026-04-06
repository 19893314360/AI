package com.rental.system.modules.tenant;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.tenant.dto.TenantProfileResponse;
import com.rental.system.modules.tenant.dto.TenantProfileUpdateRequest;
import com.rental.system.modules.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant/my/profile")
public class TenantProfileController {

    private final TenantService tenantService;

    public TenantProfileController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ApiResponse<TenantProfileResponse> detail() {
        return ApiResponse.success(tenantService.currentProfile());
    }

    @PutMapping
    public ApiResponse<TenantProfileResponse> update(@Valid @RequestBody TenantProfileUpdateRequest request) {
        return ApiResponse.success(tenantService.updateCurrentProfile(request));
    }
}
