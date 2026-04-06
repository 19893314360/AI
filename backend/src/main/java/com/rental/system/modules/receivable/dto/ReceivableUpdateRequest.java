package com.rental.system.modules.receivable.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Data;

@Data
public class ReceivableUpdateRequest {

    @NotNull(message = "应缴日期不能为空")
    private LocalDate dueDate;

    private String remark;
}
