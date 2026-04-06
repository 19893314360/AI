package com.rental.system.modules.utility.dto;

public record MeterReadingItemResponse(
    Long id,
    Long roomId,
    String roomNo,
    Long propertyId,
    String propertyName,
    Long leaseId,
    Long tenantId,
    String tenantName,
    String tenantPhone,
    String type,
    String typeLabel,
    String readingDate,
    String currentReading,
    String previousReading,
    String usageAmount,
    String unitPrice,
    String totalAmount,
    String lastPaidAt,
    String photoUrl,
    String remark,
    Long createdBy,
    String createdAt,
    boolean receivableGenerated,
    Long receivableId,
    String receivableStatus
) {
}
