package com.rental.system.modules.receivable.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReceivableVoidRequest {

    @NotBlank(message = "作废原因不能为空")
    private String reason;
}
