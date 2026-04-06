package com.rental.system.modules.room.dto;

import lombok.Data;

@Data
public class RoomPageQuery {

    private Long propertyId;

    private String roomType;

    private String status;

    private String keyword;

    private long pageNum = 1;

    private long pageSize = 10;
}

