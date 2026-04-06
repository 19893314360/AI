package com.rental.system.modules.room.dto;

import java.util.List;

public record PublicRoomDetailResponse(
    Long id,
    Long propertyId,
    String propertyName,
    String propertyAddress,
    String roomNo,
    Integer floorNo,
    String roomType,
    String area,
    String status,
    String coverImageUrl,
    String coverThumbnailUrl,
    List<String> imageUrls,
    List<PublicRoomOfferPriceResponse> offerPrices,
    String contactPhone,
    String remark
) {
}
