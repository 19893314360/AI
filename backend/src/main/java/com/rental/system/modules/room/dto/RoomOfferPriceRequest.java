package com.rental.system.modules.room.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoomOfferPriceRequest {

    @NotBlank(message = "计费方式不能为空")
    private String rentMode;

    @NotNull(message = "最低展示价不能为空")
    private BigDecimal minPrice;

    @NotNull(message = "最高展示价不能为空")
    private BigDecimal maxPrice;

    private Integer isDefaultDisplay = 0;

    private String status = "ENABLED";
}

