package com.rental.system.modules.payment;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.payment.dto.PaymentCreateRequest;
import com.rental.system.modules.payment.dto.PaymentRecordResponse;
import com.rental.system.modules.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {

    private final PaymentService paymentService;

    public AdminPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ApiResponse<PaymentRecordResponse> create(@Valid @RequestBody PaymentCreateRequest request) {
        return ApiResponse.success(paymentService.create(request));
    }

    @DeleteMapping("/{paymentId}")
    public ApiResponse<Void> delete(@PathVariable Long paymentId) {
        paymentService.delete(paymentId);
        return ApiResponse.success();
    }
}
