package com.rental.system.modules.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PaymentCreateRequest {

    @NotNull(message = "应收项不能为空")
    private Long receivableItemId;

    private LocalDateTime payDate;

    @NotNull(message = "收款金额不能为空")
    private BigDecimal payAmount;

    @NotBlank(message = "收款方式不能为空")
    private String payMethod;

    private String remark;
}

