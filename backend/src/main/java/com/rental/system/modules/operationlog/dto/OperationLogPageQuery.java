package com.rental.system.modules.operationlog.dto;

import lombok.Data;

@Data
public class OperationLogPageQuery {

    private String bizType;

    private String action;

    private Long operatorUserId;

    private String keyword;

    private long pageNum = 1;

    private long pageSize = 10;
}
