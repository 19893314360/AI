package com.rental.system.modules.lease.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class LeaseUpsertRequest {

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotNull(message = "租客不能为空")
    private Long tenantId;

    @NotNull(message = "起租日期不能为空")
    private LocalDate leaseStartDate;

    @NotNull(message = "到期日期不能为空")
    private LocalDate leaseEndDate;

    @NotBlank(message = "成交计费方式不能为空")
    private String agreedRentMode;

    @NotNull(message = "成交租金不能为空")
    private BigDecimal agreedRentAmount;

    private BigDecimal depositAmount;

    private Integer rentDueDay;

    @NotBlank(message = "租约状态不能为空")
    private String status;

    private LocalDate checkoutDate;

    private String remark;
}

