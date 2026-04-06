package com.rental.system.modules.tenant.dto;

public record TenantAccountBindResponse(
    Long tenantId,
    Long userId,
    String username,
    String role,
    String status,
    boolean accountCreated,
    boolean passwordUpdated
) {
}
