package com.rental.system.modules.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TenantProfileUpdateRequest {

    @NotBlank(message = "租客姓名不能为空")
    private String name;

    @NotBlank(message = "手机号不能为空")
    private String phone;

    private String idCardNo;

    private String emergencyContact;

    private String remark;
}
