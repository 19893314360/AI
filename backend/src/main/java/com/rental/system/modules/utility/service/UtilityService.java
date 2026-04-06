package com.rental.system.modules.utility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.tenant.entity.TenantEntity;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import com.rental.system.modules.utility.dto.MeterReadingItemResponse;
import com.rental.system.modules.utility.dto.MeterReadingPageQuery;
import com.rental.system.modules.utility.dto.MeterReadingUpsertRequest;
import com.rental.system.modules.utility.dto.UtilityPriceCreateRequest;
import com.rental.system.modules.utility.dto.UtilityPriceResponse;
import com.rental.system.modules.utility.entity.MeterReadingEntity;
import com.rental.system.modules.utility.entity.UtilityPriceEntity;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import com.rental.system.modules.utility.mapper.UtilityPriceMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UtilityService {

    private static final String TYPE_WATER = "WATER";
    private static final String TYPE_ELECTRIC = "ELECTRIC";
    private static final Set<String> SUPPORTED_TYPES = Set.of(TYPE_WATER, TYPE_ELECTRIC);
    private static final Set<String> ACTIVE_LEASE_STATUSES = Set.of("PENDING", "ACTIVE");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UtilityPriceMapper utilityPriceMapper;
    private final MeterReadingMapper meterReadingMapper;
    private final LeaseMapper leaseMapper;
    private final RoomMapper roomMapper;
    private final TenantMapper tenantMapper;
    private final PropertyMapper propertyMapper;
    private final ReceivableItemMapper receivableItemMapper;
    private final ManagementScopeService managementScopeService;
    private final OperationLogService operationLogService;

    public UtilityService(
        UtilityPriceMapper utilityPriceMapper,
        MeterReadingMapper meterReadingMapper,
        LeaseMapper leaseMapper,
        RoomMapper roomMapper,
        TenantMapper tenantMapper,
        PropertyMapper propertyMapper,
        ReceivableItemMapper receivableItemMapper,
        ManagementScopeService managementScopeService,
        OperationLogService operationLogService
    ) {
        this.utilityPriceMapper = utilityPriceMapper;
        this.meterReadingMapper = meterReadingMapper;
        this.leaseMapper = leaseMapper;
        this.roomMapper = roomMapper;
        this.tenantMapper = tenantMapper;
        this.propertyMapper = propertyMapper;
        this.receivableItemMapper = receivableItemMapper;
        this.managementScopeService = managementScopeService;
        this.operationLogService = operationLogService;
    }

    public List<UtilityPriceResponse> listPrices(String type) {
        requireLandlordAccess();
        validateOptionalType(type);
        Long ownerUserId = SecurityUtils.getCurrentUser().id();

        return utilityPriceMapper.selectList(new LambdaQueryWrapper<UtilityPriceEntity>()
                .eq(UtilityPriceEntity::getOwnerUserId, ownerUserId)
                .eq(StringUtils.hasText(type), UtilityPriceEntity::getType, type)
                .orderByAsc(UtilityPriceEntity::getType))
            .stream()
            .map(this::toUtilityPriceResponse)
            .toList();
    }

    @Transactional
    public UtilityPriceResponse createPrice(UtilityPriceCreateRequest request) {
        requireLandlordAccess();
        validateUtilityType(request.getType());
        if (request.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("水电单价必须大于 0");
        }

        Long ownerUserId = SecurityUtils.getCurrentUser().id();
        UtilityPriceEntity entity = utilityPriceMapper.selectOne(new LambdaQueryWrapper<UtilityPriceEntity>()
            .eq(UtilityPriceEntity::getOwnerUserId, ownerUserId)
            .eq(UtilityPriceEntity::getType, request.getType())
            .last("limit 1"));

        if (entity == null) {
            entity = new UtilityPriceEntity();
            entity.setOwnerUserId(ownerUserId);
            entity.setType(request.getType());
            entity.setUnitPrice(request.getUnitPrice());
            entity.setRemark(request.getRemark());
            utilityPriceMapper.insert(entity);
            operationLogService.log("UTILITY_PRICE", entity.getId(), "CREATE", null, entity);
            return toUtilityPriceResponse(utilityPriceMapper.selectById(entity.getId()));
        }

        String beforeJson = operationLogService.snapshot(entity);
        entity.setUnitPrice(request.getUnitPrice());
        entity.setRemark(request.getRemark());
        utilityPriceMapper.updateById(entity);
        operationLogService.logSnapshot("UTILITY_PRICE", entity.getId(), "UPDATE", beforeJson, operationLogService.snapshot(entity));
        return toUtilityPriceResponse(utilityPriceMapper.selectById(entity.getId()));
    }

    public PageResponse<MeterReadingItemResponse> pageAdmin(MeterReadingPageQuery query) {
        Page<MeterReadingEntity> page = buildPage(query, null);
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), mapMeterReadings(page.getRecords()));
    }

    public PageResponse<MeterReadingItemResponse> pageCurrentTenant(MeterReadingPageQuery query) {
        TenantEntity tenant = getCurrentTenant();
        List<Long> leaseIds = leaseMapper.selectList(new LambdaQueryWrapper<LeaseEntity>()
                .eq(LeaseEntity::getTenantId, tenant.getId()))
            .stream()
            .map(LeaseEntity::getId)
            .distinct()
            .toList();

        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();
        if (leaseIds.isEmpty()) {
            return PageResponse.of(pageNum, pageSize, 0, Collections.emptyList());
        }

        Page<MeterReadingEntity> page = buildPage(query, leaseIds);
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), mapMeterReadings(page.getRecords()));
    }

    public MeterReadingItemResponse detail(Long readingId) {
        MeterReadingEntity entity = getMeterReadingById(readingId);
        return mapMeterReadings(List.of(entity)).stream().findFirst().orElseThrow();
    }

    public MeterReadingItemResponse detailCurrentTenant(Long readingId) {
        MeterReadingEntity entity = getCurrentTenantMeterReading(readingId);
        return mapMeterReadings(List.of(entity)).stream().findFirst().orElseThrow();
    }

    @Transactional
    public MeterReadingItemResponse createMeterReading(MeterReadingUpsertRequest request) {
        validateMeterReadingRequest(request, null);

        MeterReadingEntity entity = new MeterReadingEntity();
        fillMeterReading(entity, request);
        entity.setCreatedBy(SecurityUtils.getCurrentUser().id());
        meterReadingMapper.insert(entity);
        operationLogService.log("METER_READING", entity.getId(), "CREATE", null, entity);
        return detail(entity.getId());
    }

    @Transactional
    public MeterReadingItemResponse updateMeterReading(Long readingId, MeterReadingUpsertRequest request) {
        MeterReadingEntity entity = getMeterReadingById(readingId);
        ensureReadingReceivableNotGenerated(
            entity.getId(),
            entity.getType(),
            "已生成应收项的抄表记录不能修改，请先作废对应账单"
        );
        validateMeterReadingRequest(request, readingId);

        String beforeJson = operationLogService.snapshot(entity);
        fillMeterReading(entity, request);
        meterReadingMapper.updateById(entity);
        operationLogService.logSnapshot("METER_READING", entity.getId(), "UPDATE", beforeJson, operationLogService.snapshot(entity));
        return detail(readingId);
    }

    @Transactional
    public void deleteMeterReading(Long readingId) {
        MeterReadingEntity entity = getMeterReadingById(readingId);
        ensureReadingReceivableNotGenerated(
            entity.getId(),
            entity.getType(),
            "已生成应收项的抄表记录不能删除，请先作废对应账单"
        );
        String beforeJson = operationLogService.snapshot(entity);
        meterReadingMapper.deleteById(readingId);
        operationLogService.logSnapshot("METER_READING", readingId, "DELETE", beforeJson, null);
    }

    public MeterReadingEntity getMeterReadingById(Long readingId) {
        MeterReadingEntity entity = meterReadingMapper.selectById(readingId);
        if (entity == null) {
            throw new BusinessException("抄表记录不存在");
        }
        managementScopeService.getAccessibleRoom(entity.getRoomId());
        return entity;
    }

    private Page<MeterReadingEntity> buildPage(MeterReadingPageQuery query, List<Long> fixedLeaseIds) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();

        if (fixedLeaseIds != null && fixedLeaseIds.isEmpty()) {
            return new Page<>(pageNum, pageSize);
        }

        validateOptionalType(query.getType());
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        if (managementScopeService.isLandlord() && (scopedRoomIds == null || scopedRoomIds.isEmpty())) {
            return new Page<>(pageNum, pageSize);
        }

        LambdaQueryWrapper<MeterReadingEntity> wrapper = new LambdaQueryWrapper<MeterReadingEntity>()
            .in(scopedRoomIds != null, MeterReadingEntity::getRoomId, scopedRoomIds)
            .eq(query.getRoomId() != null, MeterReadingEntity::getRoomId, query.getRoomId())
            .eq(query.getLeaseId() != null, MeterReadingEntity::getLeaseId, query.getLeaseId())
            .eq(StringUtils.hasText(query.getType()), MeterReadingEntity::getType, query.getType())
            .ge(query.getStartDate() != null, MeterReadingEntity::getReadingDate, query.getStartDate())
            .le(query.getEndDate() != null, MeterReadingEntity::getReadingDate, query.getEndDate())
            .in(fixedLeaseIds != null, MeterReadingEntity::getLeaseId, fixedLeaseIds)
            .orderByDesc(MeterReadingEntity::getReadingDate)
            .orderByDesc(MeterReadingEntity::getId);

        return meterReadingMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    private List<MeterReadingItemResponse> mapMeterReadings(List<MeterReadingEntity> entities) {
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, LeaseEntity> leaseMap = leaseMapper.selectBatchIds(entities.stream().map(MeterReadingEntity::getLeaseId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(LeaseEntity::getId, Function.identity()));

        Map<Long, RoomEntity> roomMap = roomMapper.selectBatchIds(entities.stream().map(MeterReadingEntity::getRoomId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(RoomEntity::getId, Function.identity()));

        Map<Long, TenantEntity> tenantMap = tenantMapper.selectBatchIds(
                leaseMap.values().stream().map(LeaseEntity::getTenantId).filter(Objects::nonNull).distinct().toList())
            .stream()
            .collect(Collectors.toMap(TenantEntity::getId, Function.identity()));

        Map<Long, PropertyEntity> propertyMap = propertyMapper.selectBatchIds(
                roomMap.values().stream().map(RoomEntity::getPropertyId).filter(Objects::nonNull).distinct().toList())
            .stream()
            .collect(Collectors.toMap(PropertyEntity::getId, Function.identity()));

        Map<Long, ReceivableItemEntity> receivableMap = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
                .in(ReceivableItemEntity::getSourceType, List.of("SYSTEM", "CHECKOUT"))
                .in(ReceivableItemEntity::getItemType, List.of(TYPE_WATER, TYPE_ELECTRIC))
                .in(ReceivableItemEntity::getSourceId, entities.stream().map(MeterReadingEntity::getId).distinct().toList())
                .eq(ReceivableItemEntity::getIsVoid, 0))
            .stream()
            .collect(Collectors.toMap(ReceivableItemEntity::getSourceId, Function.identity(), (left, right) -> left));

        return entities.stream()
            .map(entity -> {
                LeaseEntity lease = leaseMap.get(entity.getLeaseId());
                RoomEntity room = roomMap.get(entity.getRoomId());
                PropertyEntity property = room == null ? null : propertyMap.get(room.getPropertyId());
                TenantEntity tenant = lease == null ? null : tenantMap.get(lease.getTenantId());
                ReceivableItemEntity receivable = receivableMap.get(entity.getId());

                return new MeterReadingItemResponse(
                    entity.getId(),
                    entity.getRoomId(),
                    room == null ? "" : room.getRoomNo(),
                    room == null ? null : room.getPropertyId(),
                    property == null ? "" : property.getName(),
                    entity.getLeaseId(),
                    lease == null ? null : lease.getTenantId(),
                    tenant == null ? "" : tenant.getName(),
                    tenant == null ? "" : tenant.getPhone(),
                    entity.getType(),
                    typeLabel(entity.getType()),
                    toDateString(entity.getReadingDate()),
                    toDecimalString(entity.getCurrentReading()),
                    toDecimalString(entity.getPreviousReading()),
                    toDecimalString(entity.getUsageAmount()),
                    toDecimalString(entity.getUnitPrice()),
                    toDecimalString(entity.getTotalAmount()),
                    toDateTimeString(entity.getLastPaidAt()),
                    defaultString(entity.getPhotoUrl()),
                    entity.getRemark(),
                    entity.getCreatedBy(),
                    toDateTimeString(entity.getCreatedAt()),
                    receivable != null,
                    receivable == null ? null : receivable.getId(),
                    receivable == null ? "" : receivable.getStatus()
                );
            })
            .toList();
    }

    private void fillMeterReading(MeterReadingEntity entity, MeterReadingUpsertRequest request) {
        BigDecimal usageAmount = request.getCurrentReading()
            .subtract(request.getPreviousReading())
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitPrice = resolveUnitPrice(request.getType()).getUnitPrice();
        BigDecimal totalAmount = usageAmount.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

        entity.setRoomId(request.getRoomId());
        entity.setLeaseId(request.getLeaseId());
        entity.setType(request.getType());
        entity.setReadingDate(request.getReadingDate());
        entity.setCurrentReading(request.getCurrentReading());
        entity.setPreviousReading(request.getPreviousReading());
        entity.setUsageAmount(usageAmount);
        entity.setUnitPrice(unitPrice);
        entity.setTotalAmount(totalAmount);
        entity.setLastPaidAt(request.getLastPaidAt());
        entity.setPhotoUrl(request.getPhotoUrl());
        entity.setRemark(request.getRemark());
    }

    private void validateMeterReadingRequest(MeterReadingUpsertRequest request, Long excludedReadingId) {
        validateUtilityType(request.getType());

        if (request.getCurrentReading().compareTo(request.getPreviousReading()) < 0) {
            throw new BusinessException("当前刻度不能小于上次刻度");
        }

        RoomEntity room = roomMapper.selectById(request.getRoomId());
        if (room == null) {
            throw new BusinessException("房间不存在");
        }
        managementScopeService.getAccessibleRoom(room.getId());

        LeaseEntity lease = leaseMapper.selectById(request.getLeaseId());
        if (lease == null) {
            throw new BusinessException("租约不存在");
        }
        if (excludedReadingId == null && !ACTIVE_LEASE_STATUSES.contains(lease.getStatus())) {
            throw new BusinessException("历史租约不允许新增抄表记录");
        }

        if (!request.getRoomId().equals(lease.getRoomId())) {
            throw new BusinessException("抄表房间与租约不匹配");
        }

        if (request.getReadingDate().isBefore(lease.getLeaseStartDate())) {
            throw new BusinessException("抄表日期不能早于租约开始日期");
        }
        if (request.getReadingDate().isAfter(resolveLeaseEffectiveEndDate(lease))) {
            throw new BusinessException("抄表日期不能晚于租约有效结束日期");
        }

        MeterReadingEntity conflict = meterReadingMapper.selectOne(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getLeaseId, request.getLeaseId())
            .eq(MeterReadingEntity::getType, request.getType())
            .eq(MeterReadingEntity::getReadingDate, request.getReadingDate())
            .ne(excludedReadingId != null, MeterReadingEntity::getId, excludedReadingId)
            .last("limit 1"));
        if (conflict != null) {
            throw new BusinessException("同租约、同类型、同抄表日期的记录已存在");
        }

        resolveUnitPrice(request.getType());
        validateReadingContinuity(request, excludedReadingId);
    }

    private UtilityPriceEntity resolveUnitPrice(String type) {
        requireLandlordAccess();
        UtilityPriceEntity price = utilityPriceMapper.selectOne(new LambdaQueryWrapper<UtilityPriceEntity>()
            .eq(UtilityPriceEntity::getOwnerUserId, SecurityUtils.getCurrentUser().id())
            .eq(UtilityPriceEntity::getType, type)
            .last("limit 1"));
        if (price == null) {
            throw new BusinessException(typeLabel(type) + "单价尚未配置，请先维护我的水电");
        }
        return price;
    }

    private void ensureReadingReceivableNotGenerated(Long readingId, String itemType, String message) {
        Long count = receivableItemMapper.selectCount(new LambdaQueryWrapper<ReceivableItemEntity>()
            .in(ReceivableItemEntity::getSourceType, List.of("SYSTEM", "CHECKOUT"))
            .eq(ReceivableItemEntity::getSourceId, readingId)
            .eq(ReceivableItemEntity::getItemType, itemType)
            .eq(ReceivableItemEntity::getIsVoid, 0));
        if (count != null && count > 0) {
            throw new BusinessException(message);
        }
    }

    private TenantEntity getCurrentTenant() {
        Long userId = SecurityUtils.getCurrentUser().id();
        TenantEntity tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TenantEntity>()
            .eq(TenantEntity::getUserId, userId)
            .last("limit 1"));
        if (tenant == null) {
            throw new BusinessException(403, "当前账号未绑定租客信息");
        }
        return tenant;
    }

    private MeterReadingEntity getCurrentTenantMeterReading(Long readingId) {
        TenantEntity tenant = getCurrentTenant();
        MeterReadingEntity entity = meterReadingMapper.selectById(readingId);
        if (entity == null) {
            throw new BusinessException("抄表记录不存在");
        }
        LeaseEntity lease = leaseMapper.selectById(entity.getLeaseId());
        if (lease == null || !tenant.getId().equals(lease.getTenantId())) {
            throw new BusinessException(403, "无权查看该抄表记录");
        }
        return entity;
    }

    private void validateOptionalType(String type) {
        if (StringUtils.hasText(type)) {
            validateUtilityType(type);
        }
    }

    private void validateUtilityType(String type) {
        if (!SUPPORTED_TYPES.contains(type)) {
            throw new BusinessException("费用类型仅支持 WATER 或 ELECTRIC");
        }
    }

    private void requireLandlordAccess() {
        if (!managementScopeService.isLandlord()) {
            throw new BusinessException(403, "当前账号无权维护水电配置");
        }
    }

    private LocalDate resolveLeaseEffectiveEndDate(LeaseEntity lease) {
        if (lease.getCheckoutDate() != null && lease.getCheckoutDate().isBefore(lease.getLeaseEndDate())) {
            return lease.getCheckoutDate();
        }
        return lease.getLeaseEndDate();
    }

    private void validateReadingContinuity(MeterReadingUpsertRequest request, Long excludedReadingId) {
        MeterReadingEntity previous = meterReadingMapper.selectOne(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getLeaseId, request.getLeaseId())
            .eq(MeterReadingEntity::getType, request.getType())
            .lt(MeterReadingEntity::getReadingDate, request.getReadingDate())
            .ne(excludedReadingId != null, MeterReadingEntity::getId, excludedReadingId)
            .orderByDesc(MeterReadingEntity::getReadingDate)
            .orderByDesc(MeterReadingEntity::getId)
            .last("limit 1"));
        if (previous != null && previous.getCurrentReading() != null
            && previous.getCurrentReading().compareTo(request.getPreviousReading()) != 0) {
            throw new BusinessException("本次上次刻度必须等于上一条抄表的当前刻度");
        }

        MeterReadingEntity next = meterReadingMapper.selectOne(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getLeaseId, request.getLeaseId())
            .eq(MeterReadingEntity::getType, request.getType())
            .gt(MeterReadingEntity::getReadingDate, request.getReadingDate())
            .ne(excludedReadingId != null, MeterReadingEntity::getId, excludedReadingId)
            .orderByAsc(MeterReadingEntity::getReadingDate)
            .orderByAsc(MeterReadingEntity::getId)
            .last("limit 1"));
        if (next != null && next.getPreviousReading() != null
            && next.getPreviousReading().compareTo(request.getCurrentReading()) != 0) {
            throw new BusinessException("本次当前刻度必须等于下一条抄表的上次刻度");
        }
    }

    private UtilityPriceResponse toUtilityPriceResponse(UtilityPriceEntity entity) {
        LocalDateTime updatedAt = entity.getUpdatedAt() == null ? entity.getCreatedAt() : entity.getUpdatedAt();
        return new UtilityPriceResponse(
            entity.getId(),
            entity.getType(),
            typeLabel(entity.getType()),
            toDecimalString(entity.getUnitPrice()),
            defaultString(entity.getRemark()),
            toDateTimeString(updatedAt)
        );
    }

    private String typeLabel(String type) {
        if (TYPE_WATER.equals(type)) {
            return "水费";
        }
        if (TYPE_ELECTRIC.equals(type)) {
            return "电费";
        }
        return type;
    }

    private String toDateString(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private String toDateTimeString(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATETIME_FORMATTER);
    }

    private String toDecimalString(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
