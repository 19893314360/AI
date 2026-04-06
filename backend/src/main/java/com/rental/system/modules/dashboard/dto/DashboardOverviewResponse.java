package com.rental.system.modules.dashboard.dto;

public record DashboardOverviewResponse(
    long roomTotalCount,
    long vacantRoomCount,
    long reservedRoomCount,
    long occupiedRoomCount,
    String currentMonthAmountDue,
    String currentMonthAmountPaid,
    String currentMonthAmountUnpaid,
    long overdueReceivableCount,
    long expiringLeaseCount
) {
}
