package com.rental.system.modules.operationlog.dto;

public record OperationLogItemResponse(
    Long id,
    Long operatorUserId,
    String operatorUsername,
    String bizType,
    Long bizId,
    String action,
    String beforeJson,
    String afterJson,
    String createdAt
) {
}
