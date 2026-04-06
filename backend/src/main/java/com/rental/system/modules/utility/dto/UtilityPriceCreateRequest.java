package com.rental.system.modules.utility.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class UtilityPriceCreateRequest {

    @NotBlank(message = "费用类型不能为空")
    private String type;

    @NotNull(message = "单价不能为空")
    private BigDecimal unitPrice;

    private String remark;
}
