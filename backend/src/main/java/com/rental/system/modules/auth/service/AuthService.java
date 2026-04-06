package com.rental.system.modules.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.LoginUser;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.modules.auth.dto.CurrentUserResponse;
import com.rental.system.modules.auth.dto.InviteRegisterRequest;
import com.rental.system.modules.auth.dto.LoginRequest;
import com.rental.system.modules.auth.dto.LoginResponse;
import com.rental.system.modules.auth.dto.UserInfoResponse;
import com.rental.system.modules.auth.entity.UserEntity;
import com.rental.system.modules.auth.mapper.UserMapper;
import com.rental.system.modules.auth.support.JwtTokenProvider;
import com.rental.system.modules.invite.service.InviteCodeService;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.tenant.entity.TenantEntity;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import java.time.LocalDateTime;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthService {

    private static final String PLACEHOLDER_PROPERTY_ADDRESS = "待完善";
    private static final String PLACEHOLDER_PROPERTY_REMARK = "邀请码注册后自动创建，请尽快完善房屋信息。";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final InviteCodeService inviteCodeService;
    private final TenantMapper tenantMapper;
    private final PropertyMapper propertyMapper;

    public AuthService(
        UserMapper userMapper,
        PasswordEncoder passwordEncoder,
        JwtTokenProvider jwtTokenProvider,
        InviteCodeService inviteCodeService,
        TenantMapper tenantMapper,
        PropertyMapper propertyMapper
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.inviteCodeService = inviteCodeService;
        this.tenantMapper = tenantMapper;
        this.propertyMapper = propertyMapper;
    }

    public LoginResponse login(LoginRequest request) {
        String username = normalizeText(request.getUsername());
        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
            .eq(UserEntity::getUsername, username)
            .last("limit 1"));

        if (user == null || !"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(401, "账号不存在或已被禁用");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(401, "账号或密码错误");
        }

        return buildLoginResponse(user);
    }

    @Transactional
    public LoginResponse registerByInvite(InviteRegisterRequest request) {
        String username = normalizeText(request.getUsername());
        validateRegisterRequest(username);

        UserEntity existingUser = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
            .eq(UserEntity::getUsername, username)
            .last("limit 1"));
        if (existingUser != null) {
            throw new BusinessException("该账号已存在");
        }

        String role = inviteCodeService.resolveInviteRole(request.getInviteCode());

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPhone(null);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus("ENABLED");
        userMapper.insert(user);

        inviteCodeService.consumeInviteCode(request.getInviteCode(), user.getId());

        if ("TENANT".equals(role)) {
            createTenantProfile(user);
        } else if ("LANDLORD".equals(role)) {
            createLandlordProperty(user);
        }

        return buildLoginResponse(user);
    }

    public CurrentUserResponse getCurrentUser() {
        LoginUser loginUser = SecurityUtils.getCurrentUser();
        UserEntity user = userMapper.selectById(loginUser.id());
        if (user == null) {
            throw new BusinessException(401, "账号不存在或登录已失效");
        }
        return new CurrentUserResponse(loginUser.id(), loginUser.username(), user.getPhone(), loginUser.role());
    }

    private void validateRegisterRequest(String username) {
        if (!StringUtils.hasText(username)) {
            throw new BusinessException("账号不能为空");
        }
        if ("admin".equalsIgnoreCase(username)) {
            throw new BusinessException("该账号不可注册");
        }
    }

    private void createTenantProfile(UserEntity user) {
        TenantEntity tenant = new TenantEntity();
        tenant.setUserId(user.getId());
        tenant.setName(user.getUsername());
        tenant.setPhone("");
        tenantMapper.insert(tenant);
    }

    private void createLandlordProperty(UserEntity user) {
        PropertyEntity existingProperty = propertyMapper.selectOne(new LambdaQueryWrapper<PropertyEntity>()
            .eq(PropertyEntity::getOwnerUserId, user.getId())
            .last("limit 1"));
        if (existingProperty != null) {
            throw new BusinessException("房东账号已存在房屋信息");
        }

        PropertyEntity property = new PropertyEntity();
        property.setOwnerUserId(user.getId());
        property.setName(user.getUsername() + "的房屋");
        property.setAddress(PLACEHOLDER_PROPERTY_ADDRESS);
        property.setRemark(PLACEHOLDER_PROPERTY_REMARK);
        propertyMapper.insert(property);
    }

    private LoginResponse buildLoginResponse(UserEntity user) {
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRole());
        return new LoginResponse(
            jwtTokenProvider.generateToken(loginUser),
            "Bearer",
            jwtTokenProvider.getExpiresInSeconds(),
            new UserInfoResponse(user.getId(), user.getUsername(), user.getPhone(), user.getRole())
        );
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
