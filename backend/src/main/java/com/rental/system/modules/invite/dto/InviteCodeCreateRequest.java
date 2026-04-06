package com.rental.system.modules.invite.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class InviteCodeCreateRequest {

    @NotBlank(message = "邀请码角色不能为空")
    private String role;

    @Min(value = 1, message = "有效天数至少为 1 天")
    @Max(value = 365, message = "有效天数不能超过 365 天")
    private Integer expireDays;

    private String remark;
}
