package com.rental.system.modules.tenant.dto;

import lombok.Data;

@Data
public class TenantAccountBindRequest {

    private String username;

    private String password;
}
