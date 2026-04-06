package com.rental.system.modules.invite.dto;

public record InviteCodeItemResponse(
    Long id,
    String code,
    String role,
    String status,
    String remark,
    Long createdBy,
    Long usedBy,
    String expiresAt,
    String usedAt,
    String createdAt
) {
}
