package com.rental.system.modules.lease.dto;

public record TenantCurrentLeaseResponse(
    Long leaseId,
    Long roomId,
    String roomNo,
    String roomType,
    String area,
    String coverImageUrl,
    Long propertyId,
    String propertyName,
    String propertyAddress,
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
