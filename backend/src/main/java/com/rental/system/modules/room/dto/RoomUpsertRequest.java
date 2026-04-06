package com.rental.system.modules.room.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomUpsertRequest {

    private Long propertyId;

    @NotBlank(message = "房号不能为空")
    private String roomNo;

    private Integer floorNo;

    private BigDecimal area;

    @NotBlank(message = "房型不能为空")
    private String roomType;

    @NotBlank(message = "状态不能为空")
    private String status;

    private String coverImageUrl;

    private List<String> imageUrls;

    private String contactPhone;

    private String remark;
}
