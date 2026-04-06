package com.rental.system.modules.property.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PropertyUpsertRequest {

    @NotBlank(message = "房源名称不能为空")
    private String name;

    @NotBlank(message = "地址不能为空")
    private String address;

    private String remark;
}

