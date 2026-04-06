package com.rental.system.modules.room.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("room_offer_price")
public class RoomOfferPriceEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private String rentMode;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    private Integer isDefaultDisplay;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

