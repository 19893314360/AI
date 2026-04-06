package com.rental.system.modules.tenant;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.tenant.dto.TenantAccountBindRequest;
import com.rental.system.modules.tenant.dto.TenantAccountBindResponse;
import com.rental.system.modules.tenant.dto.TenantItemResponse;
import com.rental.system.modules.tenant.dto.TenantOptionResponse;
import com.rental.system.modules.tenant.dto.TenantPageQuery;
import com.rental.system.modules.tenant.dto.TenantUpsertRequest;
import com.rental.system.modules.tenant.service.TenantService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/tenants")
public class AdminTenantController {

    private final TenantService tenantService;

    public AdminTenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ApiResponse<PageResponse<TenantItemResponse>> list(TenantPageQuery query) {
        return ApiResponse.success(tenantService.page(query));
    }

    @GetMapping("/options")
    public ApiResponse<List<TenantOptionResponse>> options() {
        return ApiResponse.success(tenantService.listOptions());
    }

    @GetMapping("/search-by-username")
    public ApiResponse<TenantOptionResponse> searchByUsername(@RequestParam String username) {
        return ApiResponse.success(tenantService.searchRegisteredByUsername(username));
    }

    @GetMapping("/{tenantId}")
    public ApiResponse<TenantItemResponse> detail(@PathVariable Long tenantId) {
        return ApiResponse.success(tenantService.detail(tenantId));
    }

    @PostMapping
    public ApiResponse<TenantItemResponse> create(@Valid @RequestBody TenantUpsertRequest request) {
        return ApiResponse.success(tenantService.create(request));
    }

    @PutMapping("/{tenantId}")
    public ApiResponse<TenantItemResponse> update(
        @PathVariable Long tenantId,
        @Valid @RequestBody TenantUpsertRequest request
    ) {
        return ApiResponse.success(tenantService.update(tenantId, request));
    }

    @PostMapping("/{tenantId}/account")
    public ApiResponse<TenantAccountBindResponse> bindAccount(
        @PathVariable Long tenantId,
        @RequestBody TenantAccountBindRequest request
    ) {
        return ApiResponse.success(tenantService.bindAccount(tenantId, request));
    }

    @DeleteMapping("/{tenantId}")
    public ApiResponse<Void> delete(@PathVariable Long tenantId) {
        tenantService.delete(tenantId);
        return ApiResponse.success(null);
    }
}
