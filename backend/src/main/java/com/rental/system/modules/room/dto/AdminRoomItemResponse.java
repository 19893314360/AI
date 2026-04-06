package com.rental.system.modules.room.dto;

import java.util.List;

public record AdminRoomItemResponse(
    Long id,
    Long propertyId,
    String propertyName,
    String roomNo,
    Integer floorNo,
    String area,
    String roomType,
    String status,
    String auditStatus,
    String auditRemark,
    String coverImageUrl,
    String coverThumbnailUrl,
    List<String> imageUrls,
    String yearOfferPrice,
    String contactPhone,
    String remark
) {
}
