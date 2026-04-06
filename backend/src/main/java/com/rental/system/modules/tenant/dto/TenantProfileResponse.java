package com.rental.system.modules.tenant.dto;

public record TenantProfileResponse(
    Long id,
    String name,
    String phone,
    String idCardNo,
    String emergencyContact,
    String remark,
    String username,
    String createdAt,
    String updatedAt
) {
}
