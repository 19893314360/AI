package com.rental.system.modules.receivable.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class UtilityReceivableGenerateRequest {

    @NotEmpty(message = "抄表记录不能为空")
    private List<Long> readingIds;

    @NotNull(message = "应缴日期不能为空")
    private LocalDate dueDate;
}
