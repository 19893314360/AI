package com.rental.system.modules.room.dto;

public record PublicRoomOfferPriceResponse(
    String rentMode,
    String rentModeLabel,
    String minPrice,
    String maxPrice,
    String label
) {
}
