package com.rental.system.modules.lease.dto;

import lombok.Data;

@Data
public class LeasePageQuery {

    private Long roomId;

    private Long tenantId;

    private String status;

    private Long propertyId;

    private Boolean history;

    private long pageNum = 1;

    private long pageSize = 10;
}
