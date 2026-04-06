package com.rental.system.modules.lease.dto;

public record LeaseCheckoutPreviewResponse(
    Long settlementId,
    Long leaseId,
    String checkoutDate,
    Integer actualStayDays,
    String rentAmount,
    String waterAmount,
    String electricAmount,
    String depositAmount,
    String depositDeductAmount,
    String finalAmount,
    String remark,
    boolean confirmed
) {
}
