package com.rental.system.modules.tenant.dto;

import lombok.Data;

@Data
public class TenantPageQuery {

    private String keyword;

    private String phone;

    private long pageNum = 1;

    private long pageSize = 10;
}
