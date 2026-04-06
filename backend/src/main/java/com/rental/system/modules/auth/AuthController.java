package com.rental.system.modules.auth;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.auth.dto.CurrentUserResponse;
import com.rental.system.modules.auth.dto.InviteRegisterRequest;
import com.rental.system.modules.auth.dto.LoginRequest;
import com.rental.system.modules.auth.dto.LoginResponse;
import com.rental.system.modules.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/invite-register")
    public ApiResponse<LoginResponse> registerByInvite(@Valid @RequestBody InviteRegisterRequest request) {
        return ApiResponse.success(authService.registerByInvite(request));
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me() {
        return ApiResponse.success(authService.getCurrentUser());
    }
}
