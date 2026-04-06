package com.rental.system.modules.room.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomAuditRequest {

    @NotBlank(message = "审核结果不能为空")
    private String auditStatus;

    private String auditRemark;
}
