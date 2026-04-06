package com.rental.system.modules.lease.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class LeaseCheckoutConfirmRequest {

    @NotNull(message = "退租日期不能为空")
    private LocalDate checkoutDate;

    private BigDecimal depositDeductAmount;

    private String remark;
}
