package com.rental.system.modules.lease.dto;

public record LeaseItemResponse(
    Long id,
    Long roomId,
    String roomNo,
    Long propertyId,
    String propertyName,
    Long tenantId,
    String tenantName,
    String tenantUsername,
    String tenantPhone,
    String leaseStartDate,
    String leaseEndDate,
    String agreedRentMode,
    String agreedRentAmount,
    String depositAmount,
    Integer rentDueDay,
    String status,
    String checkoutDate,
    String remark
) {
}
