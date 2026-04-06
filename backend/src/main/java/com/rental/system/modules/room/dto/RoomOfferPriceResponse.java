package com.rental.system.modules.room.dto;

public record RoomOfferPriceResponse(
    Long id,
    Long roomId,
    String rentMode,
    String minPrice,
    String maxPrice,
    Integer isDefaultDisplay,
    String status
) {
}

