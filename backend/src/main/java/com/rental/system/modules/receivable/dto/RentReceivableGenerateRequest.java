package com.rental.system.modules.receivable.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class RentReceivableGenerateRequest {

    @NotEmpty(message = "租约不能为空")
    private List<Long> leaseIds;

    @NotNull(message = "费用开始日期不能为空")
    private LocalDate periodStartDate;

    @NotNull(message = "费用结束日期不能为空")
    private LocalDate periodEndDate;

    @NotNull(message = "应缴日期不能为空")
    private LocalDate dueDate;
}
