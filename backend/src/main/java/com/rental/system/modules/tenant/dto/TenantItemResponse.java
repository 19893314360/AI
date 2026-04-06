package com.rental.system.modules.tenant.dto;

public record TenantItemResponse(
    Long id,
    Long userId,
    String name,
    String phone,
    String idCardNo,
    String emergencyContact,
    String remark,
    boolean hasAccount,
    String username,
    String accountStatus,
    String createdAt,
    String updatedAt
) {
}
