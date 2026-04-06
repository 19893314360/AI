package com.rental.system.modules.receivable;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.payment.dto.PaymentRecordResponse;
import com.rental.system.modules.receivable.dto.ReceivableItemResponse;
import com.rental.system.modules.receivable.dto.ReceivablePageQuery;
import com.rental.system.modules.receivable.service.ReceivableService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant/my/receivables")
public class TenantReceivableController {

    private final ReceivableService receivableService;

    public TenantReceivableController(ReceivableService receivableService) {
        this.receivableService = receivableService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ReceivableItemResponse>> page(ReceivablePageQuery query) {
        return ApiResponse.success(receivableService.pageCurrentTenant(query));
    }

    @GetMapping("/{receivableId}")
    public ApiResponse<ReceivableItemResponse> detail(@PathVariable Long receivableId) {
        return ApiResponse.success(receivableService.detailCurrentTenant(receivableId));
    }

    @GetMapping("/{receivableId}/payments")
    public ApiResponse<List<PaymentRecordResponse>> payments(@PathVariable Long receivableId) {
        return ApiResponse.success(receivableService.listPaymentsCurrentTenant(receivableId));
    }
}

