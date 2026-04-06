package com.rental.system.modules.receivable.dto;

public record ReceivableItemResponse(
    Long id,
    Long leaseId,
    String leaseStatus,
    Long tenantId,
    String tenantName,
    String tenantPhone,
    Long roomId,
    String roomNo,
    Long propertyId,
    String propertyName,
    String itemType,
    String periodStartDate,
    String periodEndDate,
    String dueDate,
    String amountDue,
    String amountPaid,
    String remainingAmount,
    String status,
    boolean isOverdue,
    boolean isVoid,
    String sourceType,
    String remark
) {
}
