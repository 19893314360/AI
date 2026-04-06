package com.rental.system.modules.auth.dto;

public record CurrentUserResponse(Long id, String username, String phone, String role) {
}
