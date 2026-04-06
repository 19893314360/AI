package com.rental.system.modules.utility.dto;

public record UtilityPriceResponse(
    Long id,
    String type,
    String typeLabel,
    String unitPrice,
    String remark,
    String updatedAt
) {
}
