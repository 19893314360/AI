package com.rental.system.modules.lease;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.lease.dto.LeaseCheckoutConfirmRequest;
import com.rental.system.modules.lease.dto.LeaseCheckoutPreviewRequest;
import com.rental.system.modules.lease.dto.LeaseCheckoutPreviewResponse;
import com.rental.system.modules.lease.dto.LeaseItemResponse;
import com.rental.system.modules.lease.dto.LeasePageQuery;
import com.rental.system.modules.lease.dto.LeaseUpsertRequest;
import com.rental.system.modules.lease.service.LeaseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/leases")
public class AdminLeaseController {

    private final LeaseService leaseService;

    public AdminLeaseController(LeaseService leaseService) {
        this.leaseService = leaseService;
    }

    @GetMapping
    public ApiResponse<PageResponse<LeaseItemResponse>> page(LeasePageQuery query) {
        return ApiResponse.success(leaseService.page(query));
    }

    @GetMapping("/{leaseId}")
    public ApiResponse<LeaseItemResponse> detail(@PathVariable Long leaseId) {
        return ApiResponse.success(leaseService.detail(leaseId));
    }

    @PostMapping
    public ApiResponse<LeaseItemResponse> create(@Valid @RequestBody LeaseUpsertRequest request) {
        return ApiResponse.success(leaseService.create(request));
    }

    @PutMapping("/{leaseId}")
    public ApiResponse<LeaseItemResponse> update(
        @PathVariable Long leaseId,
        @Valid @RequestBody LeaseUpsertRequest request
    ) {
        return ApiResponse.success(leaseService.update(leaseId, request));
    }

    @DeleteMapping("/{leaseId}")
    public ApiResponse<Void> delete(@PathVariable Long leaseId) {
        leaseService.delete(leaseId);
        return ApiResponse.success(null);
    }

    @PostMapping("/{leaseId}/checkout-preview")
    public ApiResponse<LeaseCheckoutPreviewResponse> checkoutPreview(
        @PathVariable Long leaseId,
        @Valid @RequestBody LeaseCheckoutPreviewRequest request
    ) {
        return ApiResponse.success(leaseService.previewCheckout(leaseId, request));
    }

    @PostMapping("/{leaseId}/checkout-confirm")
    public ApiResponse<LeaseCheckoutPreviewResponse> checkoutConfirm(
        @PathVariable Long leaseId,
        @Valid @RequestBody LeaseCheckoutConfirmRequest request
    ) {
        return ApiResponse.success(leaseService.confirmCheckout(leaseId, request));
    }
}
