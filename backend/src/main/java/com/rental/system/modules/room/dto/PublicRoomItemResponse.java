package com.rental.system.modules.room.dto;

import java.util.List;

public record PublicRoomItemResponse(
    Long id,
    Long propertyId,
    String propertyName,
    String roomNo,
    String roomType,
    String area,
    String status,
    String coverImageUrl,
    String coverThumbnailUrl,
    List<String> imageUrls,
    YearOfferPriceResponse yearOfferPrice
) {
}
