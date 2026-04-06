package com.rental.system.modules.payment.dto;

public record PaymentRecordResponse(
    Long id,
    Long receivableItemId,
    String payDate,
    String payAmount,
    String payMethod,
    String remark,
    Long createdBy
) {
}

