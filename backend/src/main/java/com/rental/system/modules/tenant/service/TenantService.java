package com.rental.system.modules.tenant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.LoginUser;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.modules.auth.entity.UserEntity;
import com.rental.system.modules.auth.mapper.UserMapper;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.tenant.dto.TenantAccountBindRequest;
import com.rental.system.modules.tenant.dto.TenantAccountBindResponse;
import com.rental.system.modules.tenant.dto.TenantItemResponse;
import com.rental.system.modules.tenant.dto.TenantOptionResponse;
import com.rental.system.modules.tenant.dto.TenantPageQuery;
import com.rental.system.modules.tenant.dto.TenantProfileResponse;
import com.rental.system.modules.tenant.dto.TenantProfileUpdateRequest;
import com.rental.system.modules.tenant.dto.TenantUpsertRequest;
import com.rental.system.modules.tenant.entity.TenantEntity;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TenantService {

    private final TenantMapper tenantMapper;
    private final UserMapper userMapper;
    private final LeaseMapper leaseMapper;
    private final ReceivableItemMapper receivableItemMapper;
    private final PasswordEncoder passwordEncoder;

    public TenantService(
        TenantMapper tenantMapper,
        UserMapper userMapper,
        LeaseMapper leaseMapper,
        ReceivableItemMapper receivableItemMapper,
        PasswordEncoder passwordEncoder
    ) {
        this.tenantMapper = tenantMapper;
        this.userMapper = userMapper;
        this.leaseMapper = leaseMapper;
        this.receivableItemMapper = receivableItemMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResponse<TenantItemResponse> page(TenantPageQuery query) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();

        LambdaQueryWrapper<TenantEntity> wrapper = new LambdaQueryWrapper<TenantEntity>()
            .and(StringUtils.hasText(query.getKeyword()), q -> q
                .like(TenantEntity::getName, query.getKeyword())
                .or()
                .like(TenantEntity::getPhone, query.getKeyword()))
            .like(StringUtils.hasText(query.getPhone()), TenantEntity::getPhone, query.getPhone())
            .orderByDesc(TenantEntity::getId);

        Page<TenantEntity> page = tenantMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), mapItems(page.getRecords()));
    }

    public List<TenantOptionResponse> listOptions() {
        List<TenantEntity> tenants = tenantMapper.selectList(new LambdaQueryWrapper<TenantEntity>()
            .orderByDesc(TenantEntity::getId));
        if (tenants.isEmpty()) {
            return List.of();
        }

        Map<Long, UserEntity> userMap = userMapper.selectBatchIds(tenants.stream()
                .map(TenantEntity::getUserId)
                .filter(id -> id != null)
                .distinct()
                .toList())
            .stream()
            .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        return tenants.stream()
            .map(item -> {
                UserEntity user = item.getUserId() == null ? null : userMap.get(item.getUserId());
                return new TenantOptionResponse(
                    item.getId(),
                    item.getName(),
                    user == null ? "" : defaultString(user.getUsername()),
                    defaultString(item.getPhone())
                );
            })
            .toList();
    }

    public TenantOptionResponse searchRegisteredByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new BusinessException("账号不能为空");
        }

        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
            .eq(UserEntity::getUsername, username.trim())
            .last("limit 1"));
        if (user == null || !"TENANT".equals(user.getRole()) || !"ENABLED".equals(user.getStatus())) {
            throw new BusinessException("该账号不存在或不是可用的租客账号");
        }

        TenantEntity tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TenantEntity>()
            .eq(TenantEntity::getUserId, user.getId())
            .last("limit 1"));
        if (tenant == null) {
            throw new BusinessException("该租客账号尚未绑定租客资料");
        }

        return new TenantOptionResponse(
            tenant.getId(),
            tenant.getName(),
            defaultString(user.getUsername()),
            defaultString(tenant.getPhone())
        );
    }

    public TenantItemResponse detail(Long tenantId) {
        TenantEntity tenant = getById(tenantId);
        return mapItems(List.of(tenant)).stream().findFirst().orElseThrow();
    }

    public TenantProfileResponse currentProfile() {
        LoginUser currentUser = SecurityUtils.getCurrentUser();
        TenantEntity tenant = getByUserId(currentUser.id());
        return mapCurrentProfile(tenant, currentUser.username());
    }

    public TenantProfileResponse updateCurrentProfile(TenantProfileUpdateRequest request) {
        LoginUser currentUser = SecurityUtils.getCurrentUser();
        TenantEntity tenant = getByUserId(currentUser.id());
        ensurePhoneUnique(request.getPhone(), tenant.getId());
        fillTenant(
            tenant,
            request.getName(),
            request.getPhone(),
            request.getIdCardNo(),
            request.getEmergencyContact(),
            request.getRemark()
        );
        tenantMapper.updateById(tenant);
        return mapCurrentProfile(tenant, currentUser.username());
    }

    public TenantItemResponse create(TenantUpsertRequest request) {
        ensurePhoneUnique(request.getPhone(), null);
        TenantEntity entity = new TenantEntity();
        fillTenant(entity, request);
        tenantMapper.insert(entity);
        return detail(entity.getId());
    }

    public TenantItemResponse update(Long tenantId, TenantUpsertRequest request) {
        TenantEntity entity = getById(tenantId);
        ensurePhoneUnique(request.getPhone(), tenantId);
        fillTenant(entity, request);
        tenantMapper.updateById(entity);
        return detail(tenantId);
    }

    @Transactional
    public TenantAccountBindResponse bindAccount(Long tenantId, TenantAccountBindRequest request) {
        TenantEntity tenant = getById(tenantId);
        String username = StringUtils.hasText(request.getUsername()) ? request.getUsername().trim() : tenant.getPhone();
        if (!StringUtils.hasText(username)) {
            throw new BusinessException("租客手机号为空时，必须手动填写登录用户名");
        }

        String password = StringUtils.hasText(request.getPassword()) ? request.getPassword() : null;
        UserEntity existingByUsername = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
            .eq(UserEntity::getUsername, username)
            .last("limit 1"));

        UserEntity user;
        boolean accountCreated = false;
        if (tenant.getUserId() != null) {
            user = userMapper.selectById(tenant.getUserId());
            if (user == null) {
                throw new BusinessException("租客绑定的账号不存在");
            }
            if (existingByUsername != null && !existingByUsername.getId().equals(user.getId())) {
                throw new BusinessException("用户名已存在");
            }
        } else {
            if (existingByUsername != null) {
                throw new BusinessException("用户名已存在");
            }
            if (!StringUtils.hasText(password)) {
                throw new BusinessException("首次绑定租客账号时必须设置初始密码");
            }
            user = new UserEntity();
            user.setRole("TENANT");
            accountCreated = true;
        }

        user.setUsername(username);
        user.setStatus("ENABLED");

        boolean passwordUpdated = false;
        if (StringUtils.hasText(password)) {
            user.setPasswordHash(passwordEncoder.encode(password));
            passwordUpdated = true;
        }

        if (user.getId() == null) {
            userMapper.insert(user);
            tenant.setUserId(user.getId());
            tenantMapper.updateById(tenant);
        } else {
            userMapper.updateById(user);
        }

        return new TenantAccountBindResponse(
            tenant.getId(),
            user.getId(),
            user.getUsername(),
            user.getRole(),
            user.getStatus(),
            accountCreated,
            passwordUpdated
        );
    }

    @Transactional
    public void delete(Long tenantId) {
        TenantEntity tenant = getById(tenantId);

        Long leaseCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getTenantId, tenantId));
        if (leaseCount != null && leaseCount > 0) {
            throw new BusinessException("该租客下仍有关联租约，不能删除");
        }

        Long receivableCount = receivableItemMapper.selectCount(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getTenantId, tenantId));
        if (receivableCount != null && receivableCount > 0) {
            throw new BusinessException("该租客下仍有关联应收项，不能删除");
        }

        tenantMapper.deleteById(tenantId);
        if (tenant.getUserId() != null) {
            userMapper.deleteById(tenant.getUserId());
        }
    }

    private TenantEntity getById(Long tenantId) {
        TenantEntity tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            throw new BusinessException("租客不存在");
        }
        return tenant;
    }

    private TenantEntity getByUserId(Long userId) {
        TenantEntity tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TenantEntity>()
            .eq(TenantEntity::getUserId, userId)
            .last("limit 1"));
        if (tenant == null) {
            throw new BusinessException("当前租客信息不存在");
        }
        return tenant;
    }

    private List<TenantItemResponse> mapItems(List<TenantEntity> tenants) {
        if (tenants.isEmpty()) {
            return List.of();
        }

        List<Long> userIds = tenants.stream()
            .map(TenantEntity::getUserId)
            .filter(id -> id != null)
            .distinct()
            .toList();
        Map<Long, UserEntity> userMap = userIds.isEmpty()
            ? Map.of()
            : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        return tenants.stream()
            .map(tenant -> {
                UserEntity user = tenant.getUserId() == null ? null : userMap.get(tenant.getUserId());
                return new TenantItemResponse(
                    tenant.getId(),
                    tenant.getUserId(),
                    tenant.getName(),
                    defaultString(tenant.getPhone()),
                    defaultString(tenant.getIdCardNo()),
                    defaultString(tenant.getEmergencyContact()),
                    defaultString(tenant.getRemark()),
                    user != null,
                    user == null ? "" : defaultString(user.getUsername()),
                    user == null ? "" : defaultString(user.getStatus()),
                    tenant.getCreatedAt() == null ? "" : tenant.getCreatedAt().toString(),
                    tenant.getUpdatedAt() == null ? "" : tenant.getUpdatedAt().toString()
                );
            })
            .toList();
    }

    private TenantProfileResponse mapCurrentProfile(TenantEntity tenant, String username) {
        return new TenantProfileResponse(
            tenant.getId(),
            defaultString(tenant.getName()),
            defaultString(tenant.getPhone()),
            defaultString(tenant.getIdCardNo()),
            defaultString(tenant.getEmergencyContact()),
            defaultString(tenant.getRemark()),
            defaultString(username),
            tenant.getCreatedAt() == null ? "" : tenant.getCreatedAt().toString(),
            tenant.getUpdatedAt() == null ? "" : tenant.getUpdatedAt().toString()
        );
    }

    private void fillTenant(TenantEntity entity, TenantUpsertRequest request) {
        fillTenant(
            entity,
            request.getName(),
            request.getPhone(),
            request.getIdCardNo(),
            request.getEmergencyContact(),
            request.getRemark()
        );
    }

    private void fillTenant(
        TenantEntity entity,
        String name,
        String phone,
        String idCardNo,
        String emergencyContact,
        String remark
    ) {
        entity.setName(name);
        entity.setPhone(phone);
        entity.setIdCardNo(idCardNo);
        entity.setEmergencyContact(emergencyContact);
        entity.setRemark(remark);
    }

    private void ensurePhoneUnique(String phone, Long excludedTenantId) {
        TenantEntity existing = tenantMapper.selectOne(new LambdaQueryWrapper<TenantEntity>()
            .eq(TenantEntity::getPhone, phone)
            .ne(excludedTenantId != null, TenantEntity::getId, excludedTenantId)
            .last("limit 1"));
        if (existing != null) {
            throw new BusinessException("手机号已存在");
        }
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
