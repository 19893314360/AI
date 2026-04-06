package com.rental.system.modules.invite;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.invite.dto.InviteCodeCreateRequest;
import com.rental.system.modules.invite.dto.InviteCodeItemResponse;
import com.rental.system.modules.invite.service.InviteCodeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/invite-codes")
public class AdminInviteCodeController {

    private final InviteCodeService inviteCodeService;

    public AdminInviteCodeController(InviteCodeService inviteCodeService) {
        this.inviteCodeService = inviteCodeService;
    }

    @GetMapping
    public ApiResponse<List<InviteCodeItemResponse>> list() {
        return ApiResponse.success(inviteCodeService.list());
    }

    @PostMapping
    public ApiResponse<InviteCodeItemResponse> create(@Valid @RequestBody InviteCodeCreateRequest request) {
        return ApiResponse.success(inviteCodeService.create(request));
    }
}
