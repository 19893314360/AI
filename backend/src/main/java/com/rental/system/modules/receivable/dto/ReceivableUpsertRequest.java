package com.rental.system.modules.receivable.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class ReceivableUpsertRequest {

    @NotNull(message = "租约不能为空")
    private Long leaseId;

    @NotNull(message = "租客不能为空")
    private Long tenantId;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotBlank(message = "费用类型不能为空")
    private String itemType;

    @NotNull(message = "费用开始日期不能为空")
    private LocalDate periodStartDate;

    @NotNull(message = "费用结束日期不能为空")
    private LocalDate periodEndDate;

    @NotNull(message = "应缴日期不能为空")
    private LocalDate dueDate;

    @NotNull(message = "应缴金额不能为空")
    private BigDecimal amountDue;

    private String remark;
}

