package com.rental.system.modules.receivable;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.payment.dto.PaymentRecordResponse;
import com.rental.system.modules.receivable.dto.ReceivableItemResponse;
import com.rental.system.modules.receivable.dto.ReceivablePageQuery;
import com.rental.system.modules.receivable.dto.ReceivableUpdateRequest;
import com.rental.system.modules.receivable.dto.ReceivableUpsertRequest;
import com.rental.system.modules.receivable.dto.ReceivableVoidRequest;
import com.rental.system.modules.receivable.dto.RentReceivableGenerateRequest;
import com.rental.system.modules.receivable.dto.UtilityReceivableGenerateRequest;
import com.rental.system.modules.receivable.service.ReceivableService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/receivables")
public class AdminReceivableController {

    private final ReceivableService receivableService;

    public AdminReceivableController(ReceivableService receivableService) {
        this.receivableService = receivableService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ReceivableItemResponse>> page(ReceivablePageQuery query) {
        return ApiResponse.success(receivableService.pageAdmin(query));
    }

    @GetMapping("/{receivableId}")
    public ApiResponse<ReceivableItemResponse> detail(@PathVariable Long receivableId) {
        return ApiResponse.success(receivableService.detail(receivableId));
    }

    @PostMapping
    public ApiResponse<ReceivableItemResponse> create(@Valid @RequestBody ReceivableUpsertRequest request) {
        return ApiResponse.success(receivableService.create(request));
    }

    @PutMapping("/{receivableId}")
    public ApiResponse<ReceivableItemResponse> update(
        @PathVariable Long receivableId,
        @Valid @RequestBody ReceivableUpdateRequest request
    ) {
        return ApiResponse.success(receivableService.update(receivableId, request));
    }

    @PutMapping("/{receivableId}/void")
    public ApiResponse<ReceivableItemResponse> voidReceivable(
        @PathVariable Long receivableId,
        @Valid @RequestBody ReceivableVoidRequest request
    ) {
        return ApiResponse.success(receivableService.voidReceivable(receivableId, request.getReason()));
    }

    @PostMapping("/rent/generate")
    public ApiResponse<List<ReceivableItemResponse>> generateRentReceivables(
        @Valid @RequestBody RentReceivableGenerateRequest request
    ) {
        return ApiResponse.success(receivableService.generateRentReceivables(
            request.getLeaseIds(),
            request.getPeriodStartDate(),
            request.getPeriodEndDate(),
            request.getDueDate()
        ));
    }

    @PostMapping("/utilities/generate")
    public ApiResponse<List<ReceivableItemResponse>> generateUtilities(
        @Valid @RequestBody UtilityReceivableGenerateRequest request
    ) {
        return ApiResponse.success(receivableService.generateUtilityReceivables(request.getReadingIds(), request.getDueDate()));
    }

    @GetMapping("/{receivableId}/payments")
    public ApiResponse<List<PaymentRecordResponse>> payments(@PathVariable Long receivableId) {
        return ApiResponse.success(receivableService.listPayments(receivableId));
    }
}
