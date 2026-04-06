package com.rental.system.modules.invite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.modules.invite.dto.InviteCodeCreateRequest;
import com.rental.system.modules.invite.dto.InviteCodeItemResponse;
import com.rental.system.modules.invite.entity.InviteCodeEntity;
import com.rental.system.modules.invite.mapper.InviteCodeMapper;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class InviteCodeService {

    private static final String STATUS_UNUSED = "UNUSED";
    private static final String STATUS_USED = "USED";
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final InviteCodeMapper inviteCodeMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    public InviteCodeService(InviteCodeMapper inviteCodeMapper) {
        this.inviteCodeMapper = inviteCodeMapper;
    }

    public List<InviteCodeItemResponse> list() {
        SecurityUtils.requireAdmin();
        return inviteCodeMapper.selectList(new LambdaQueryWrapper<InviteCodeEntity>()
                .orderByDesc(InviteCodeEntity::getId))
            .stream()
            .map(this::toItemResponse)
            .toList();
    }

    public InviteCodeItemResponse create(InviteCodeCreateRequest request) {
        SecurityUtils.requireAdmin();

        InviteCodeEntity entity = new InviteCodeEntity();
        entity.setCode(generateUniqueCode());
        entity.setRole(normalizeRole(request.getRole()));
        entity.setStatus(STATUS_UNUSED);
        entity.setRemark(normalizeNullableText(request.getRemark()));
        entity.setCreatedBy(SecurityUtils.getCurrentUser().id());
        entity.setExpiresAt(request.getExpireDays() == null ? null : LocalDateTime.now().plusDays(request.getExpireDays()));
        inviteCodeMapper.insert(entity);
        return toItemResponse(entity);
    }

    public String resolveInviteRole(String rawCode) {
        return getUsableInviteCode(rawCode).getRole();
    }

    public void consumeInviteCode(String rawCode, Long userId) {
        InviteCodeEntity entity = getUsableInviteCode(rawCode);

        InviteCodeEntity updateEntity = new InviteCodeEntity();
        updateEntity.setStatus(STATUS_USED);
        updateEntity.setUsedBy(userId);
        updateEntity.setUsedAt(LocalDateTime.now());

        int updated = inviteCodeMapper.update(updateEntity, new LambdaUpdateWrapper<InviteCodeEntity>()
            .eq(InviteCodeEntity::getId, entity.getId())
            .eq(InviteCodeEntity::getStatus, STATUS_UNUSED));
        if (updated == 0) {
            throw new BusinessException("邀请码已使用");
        }
    }

    private InviteCodeEntity getUsableInviteCode(String rawCode) {
        InviteCodeEntity entity = inviteCodeMapper.selectOne(new LambdaQueryWrapper<InviteCodeEntity>()
            .eq(InviteCodeEntity::getCode, normalizeCode(rawCode))
            .last("limit 1"));
        if (entity == null) {
            throw new BusinessException("邀请码不存在");
        }
        if (!STATUS_UNUSED.equals(entity.getStatus())) {
            throw new BusinessException("邀请码已使用");
        }
        if (entity.getExpiresAt() != null && entity.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("邀请码已过期");
        }
        return entity;
    }

    private InviteCodeItemResponse toItemResponse(InviteCodeEntity entity) {
        return new InviteCodeItemResponse(
            entity.getId(),
            entity.getCode(),
            entity.getRole(),
            resolveDisplayStatus(entity),
            defaultString(entity.getRemark()),
            entity.getCreatedBy(),
            entity.getUsedBy(),
            formatDateTime(entity.getExpiresAt()),
            formatDateTime(entity.getUsedAt()),
            formatDateTime(entity.getCreatedAt())
        );
    }

    private String resolveDisplayStatus(InviteCodeEntity entity) {
        if (STATUS_USED.equals(entity.getStatus())) {
            return STATUS_USED;
        }
        if (entity.getExpiresAt() != null && entity.getExpiresAt().isBefore(LocalDateTime.now())) {
            return "EXPIRED";
        }
        return STATUS_UNUSED;
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = randomCode();
            Long count = inviteCodeMapper.selectCount(new LambdaQueryWrapper<InviteCodeEntity>()
                .eq(InviteCodeEntity::getCode, candidate));
            if (count == null || count == 0) {
                return candidate;
            }
        }
        throw new BusinessException("邀请码生成失败，请稍后重试");
    }

    private String randomCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int index = 0; index < CODE_LENGTH; index++) {
            int charIndex = secureRandom.nextInt(CODE_CHARS.length());
            builder.append(CODE_CHARS.charAt(charIndex));
        }
        return builder.toString();
    }

    private String normalizeCode(String code) {
        return normalizeText(code).toUpperCase();
    }

    private String normalizeRole(String role) {
        String normalized = normalizeText(role).toUpperCase();
        if (!"LANDLORD".equals(normalized) && !"TENANT".equals(normalized)) {
            throw new BusinessException("邀请码角色仅支持 LANDLORD 或 TENANT");
        }
        return normalized;
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizeNullableText(String value) {
        String normalized = normalizeText(value);
        return normalized.isEmpty() ? null : normalized;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.toString();
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
