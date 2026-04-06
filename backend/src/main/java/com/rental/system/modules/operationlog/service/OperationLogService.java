package com.rental.system.modules.operationlog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.auth.entity.UserEntity;
import com.rental.system.modules.auth.mapper.UserMapper;
import com.rental.system.modules.operationlog.dto.OperationLogItemResponse;
import com.rental.system.modules.operationlog.dto.OperationLogPageQuery;
import com.rental.system.common.security.LoginUser;
import com.rental.system.modules.operationlog.entity.OperationLogEntity;
import com.rental.system.modules.operationlog.mapper.OperationLogMapper;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OperationLogService {

    private static final String EMPTY_JSON_OBJECT = "{}";
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OperationLogMapper operationLogMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    public OperationLogService(OperationLogMapper operationLogMapper, UserMapper userMapper, ObjectMapper objectMapper) {
        this.operationLogMapper = operationLogMapper;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    public PageResponse<OperationLogItemResponse> page(OperationLogPageQuery query) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();

        LambdaQueryWrapper<OperationLogEntity> wrapper = new LambdaQueryWrapper<OperationLogEntity>()
            .eq(StringUtils.hasText(query.getBizType()), OperationLogEntity::getBizType, query.getBizType())
            .eq(StringUtils.hasText(query.getAction()), OperationLogEntity::getAction, query.getAction())
            .eq(query.getOperatorUserId() != null, OperationLogEntity::getOperatorUserId, query.getOperatorUserId())
            .and(StringUtils.hasText(query.getKeyword()), q -> q
                .like(OperationLogEntity::getBizType, query.getKeyword())
                .or()
                .like(OperationLogEntity::getAction, query.getKeyword())
                .or()
                .like(OperationLogEntity::getBeforeJson, query.getKeyword())
                .or()
                .like(OperationLogEntity::getAfterJson, query.getKeyword()))
            .orderByDesc(OperationLogEntity::getCreatedAt)
            .orderByDesc(OperationLogEntity::getId);

        Page<OperationLogEntity> page = operationLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), page.getRecords().isEmpty()
            ? Collections.emptyList()
            : mapItems(page.getRecords()));
    }

    public String snapshot(Object value) {
        if (value == null) {
            return null;
        }
        return objectMapper.valueToTree(value).toString();
    }

    public void logSnapshot(String bizType, Long bizId, String action, String beforeJson, String afterJson) {
        OperationLogEntity entity = new OperationLogEntity();
        entity.setOperatorUserId(resolveCurrentOperatorUserId());
        entity.setBizType(bizType);
        entity.setBizId(bizId);
        entity.setAction(action);
        entity.setBeforeJson(normalizeJson(beforeJson));
        entity.setAfterJson(normalizeJson(afterJson));
        operationLogMapper.insert(entity);
    }

    public void log(String bizType, Long bizId, String action, Object beforeState, Object afterState) {
        logSnapshot(bizType, bizId, action, snapshot(beforeState), snapshot(afterState));
    }

    private java.util.List<OperationLogItemResponse> mapItems(java.util.List<OperationLogEntity> entities) {
        Map<Long, UserEntity> userMap = userMapper.selectBatchIds(entities.stream()
                .map(OperationLogEntity::getOperatorUserId)
                .filter(id -> id != null)
                .distinct()
                .toList())
            .stream()
            .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        return entities.stream()
            .map(entity -> {
                UserEntity operator = entity.getOperatorUserId() == null ? null : userMap.get(entity.getOperatorUserId());
                return new OperationLogItemResponse(
                    entity.getId(),
                    entity.getOperatorUserId(),
                    operator == null ? "" : operator.getUsername(),
                    entity.getBizType(),
                    entity.getBizId(),
                    entity.getAction(),
                    entity.getBeforeJson(),
                    entity.getAfterJson(),
                    entity.getCreatedAt() == null ? "" : entity.getCreatedAt().format(DATETIME_FORMATTER)
                );
            })
            .toList();
    }

    private Long resolveCurrentOperatorUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof LoginUser loginUser) {
            return loginUser.id();
        }
        return null;
    }

    private String normalizeJson(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        String trimmed = json.trim();
        return trimmed.isEmpty() ? EMPTY_JSON_OBJECT : trimmed;
    }
}
