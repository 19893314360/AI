package com.rental.system.modules.receivable.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.common.util.RentAmountCalculator;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.payment.dto.PaymentRecordResponse;
import com.rental.system.modules.payment.entity.PaymentRecordEntity;
import com.rental.system.modules.payment.mapper.PaymentRecordMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.dto.ReceivableItemResponse;
import com.rental.system.modules.receivable.dto.ReceivablePageQuery;
import com.rental.system.modules.receivable.dto.ReceivableUpdateRequest;
import com.rental.system.modules.receivable.dto.ReceivableUpsertRequest;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.tenant.entity.TenantEntity;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import com.rental.system.modules.utility.entity.MeterReadingEntity;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
public class ReceivableService {

    private static final Set<String> SUPPORTED_ITEM_TYPES = Set.of("RENT", "WATER", "ELECTRIC");
    private static final List<String> CURRENT_LEASE_STATUSES = List.of("PENDING", "ACTIVE");

    private final ReceivableItemMapper receivableItemMapper;
    private final LeaseMapper leaseMapper;
    private final TenantMapper tenantMapper;
    private final RoomMapper roomMapper;
    private final PropertyMapper propertyMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final MeterReadingMapper meterReadingMapper;
    private final ManagementScopeService managementScopeService;
    private final OperationLogService operationLogService;

    public ReceivableService(
        ReceivableItemMapper receivableItemMapper,
        LeaseMapper leaseMapper,
        TenantMapper tenantMapper,
        RoomMapper roomMapper,
        PropertyMapper propertyMapper,
        PaymentRecordMapper paymentRecordMapper,
        MeterReadingMapper meterReadingMapper,
        ManagementScopeService managementScopeService,
        OperationLogService operationLogService
    ) {
        this.receivableItemMapper = receivableItemMapper;
        this.leaseMapper = leaseMapper;
        this.tenantMapper = tenantMapper;
        this.roomMapper = roomMapper;
        this.propertyMapper = propertyMapper;
        this.paymentRecordMapper = paymentRecordMapper;
        this.meterReadingMapper = meterReadingMapper;
        this.managementScopeService = managementScopeService;
        this.operationLogService = operationLogService;
    }

    public PageResponse<ReceivableItemResponse> pageAdmin(ReceivablePageQuery query) {
        Page<ReceivableItemEntity> page = buildPage(query, null);
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), mapReceivables(page.getRecords()));
    }

    public PageResponse<ReceivableItemResponse> pageCurrentTenant(ReceivablePageQuery query) {
        TenantEntity tenant = getCurrentTenant();
        Page<ReceivableItemEntity> page = buildPage(query, tenant.getId());
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), mapReceivables(page.getRecords()));
    }

    public ReceivableItemResponse detail(Long receivableId) {
        ReceivableItemEntity entity = getById(receivableId);
        return mapReceivables(List.of(entity)).stream().findFirst().orElseThrow();
    }

    public ReceivableItemResponse detailCurrentTenant(Long receivableId) {
        TenantEntity tenant = getCurrentTenant();
        ReceivableItemEntity entity = getById(receivableId);
        if (!tenant.getId().equals(entity.getTenantId())) {
            throw new BusinessException(403, "无权限查看该账单");
        }
        return mapReceivables(List.of(entity)).stream().findFirst().orElseThrow();
    }

    public ReceivableItemResponse create(ReceivableUpsertRequest request) {
        validateCreateRequest(request);

        ReceivableItemEntity entity = new ReceivableItemEntity();
        entity.setLeaseId(request.getLeaseId());
        entity.setTenantId(request.getTenantId());
        entity.setRoomId(request.getRoomId());
        entity.setItemType(request.getItemType());
        entity.setPeriodStartDate(request.getPeriodStartDate());
        entity.setPeriodEndDate(request.getPeriodEndDate());
        entity.setDueDate(request.getDueDate());
        entity.setAmountDue(request.getAmountDue());
        entity.setAmountPaid(BigDecimal.ZERO);
        entity.setStatus("UNPAID");
        entity.setIsVoid(0);
        entity.setSourceType("MANUAL");
        entity.setRemark(request.getRemark());
        receivableItemMapper.insert(entity);
        operationLogService.log("RECEIVABLE", entity.getId(), "CREATE", null, entity);

        return detail(entity.getId());
    }

    public ReceivableItemResponse update(Long receivableId, ReceivableUpdateRequest request) {
        ReceivableItemEntity entity = getById(receivableId);
        if (entity.getIsVoid() == 1) {
            throw new BusinessException("已作废的应收项不能修改");
        }
        String beforeJson = operationLogService.snapshot(entity);
        entity.setDueDate(request.getDueDate());
        entity.setRemark(request.getRemark());
        receivableItemMapper.updateById(entity);
        operationLogService.logSnapshot("RECEIVABLE", entity.getId(), "UPDATE", beforeJson, operationLogService.snapshot(entity));
        return detail(receivableId);
    }

    public ReceivableItemResponse voidReceivable(Long receivableId, String reason) {
        ReceivableItemEntity entity = getById(receivableId);
        if (entity.getIsVoid() == 1) {
            throw new BusinessException("该应收项已作废");
        }
        if (hasPayments(entity.getId()) || entity.getAmountPaid().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("已有收款记录的应收项不能直接作废");
        }

        String beforeJson = operationLogService.snapshot(entity);
        entity.setIsVoid(1);
        entity.setVoidedAt(LocalDateTime.now());
        entity.setVoidReason(reason);
        receivableItemMapper.updateById(entity);
        operationLogService.logSnapshot("RECEIVABLE", entity.getId(), "VOID", beforeJson, operationLogService.snapshot(entity));
        return detail(receivableId);
    }

    @Transactional
    public List<ReceivableItemResponse> generateRentReceivables(
        List<Long> leaseIds,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate dueDate
    ) {
        if (leaseIds == null || leaseIds.isEmpty()) {
            throw new BusinessException("租约不能为空");
        }
        if (periodStartDate == null || periodEndDate == null) {
            throw new BusinessException("费用周期不能为空");
        }
        if (periodStartDate.isAfter(periodEndDate)) {
            throw new BusinessException("费用开始日期不能晚于结束日期");
        }
        if (dueDate == null) {
            throw new BusinessException("应缴日期不能为空");
        }

        List<Long> distinctLeaseIds = leaseIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (distinctLeaseIds.isEmpty()) {
            throw new BusinessException("租约不能为空");
        }

        Map<Long, LeaseEntity> leaseMap = leaseMapper.selectBatchIds(distinctLeaseIds).stream()
            .collect(Collectors.toMap(LeaseEntity::getId, Function.identity()));

        List<RentGenerationPlan> plans = new ArrayList<>();
        for (Long leaseId : distinctLeaseIds) {
            LeaseEntity lease = leaseMap.get(leaseId);
            if (lease == null) {
                throw new BusinessException("租约不存在: " + leaseId);
            }
            managementScopeService.getAccessibleRoom(lease.getRoomId());

            LocalDate leaseEffectiveEndDate = resolveLeaseEffectiveEndDate(lease);
            LocalDate actualStartDate = periodStartDate.isAfter(lease.getLeaseStartDate()) ? periodStartDate : lease.getLeaseStartDate();
            LocalDate actualEndDate = periodEndDate.isBefore(leaseEffectiveEndDate) ? periodEndDate : leaseEffectiveEndDate;
            if (actualStartDate.isAfter(actualEndDate)) {
                throw new BusinessException("租约在所选周期内无有效租金天数: " + leaseId);
            }

            BigDecimal amountDue = RentAmountCalculator.calculate(
                lease.getAgreedRentAmount(),
                lease.getAgreedRentMode(),
                actualStartDate,
                actualEndDate
            );
            plans.add(new RentGenerationPlan(lease, actualStartDate, actualEndDate, amountDue));
        }

        List<ReceivableItemEntity> existingReceivables = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getItemType, "RENT")
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .in(ReceivableItemEntity::getLeaseId, distinctLeaseIds));

        List<Long> overlappedLeaseIds = plans.stream()
            .filter(plan -> existingReceivables.stream().anyMatch(existing -> Objects.equals(existing.getLeaseId(), plan.lease().getId())
                && periodsOverlap(existing.getPeriodStartDate(), existing.getPeriodEndDate(), plan.periodStartDate(), plan.periodEndDate())))
            .map(plan -> plan.lease().getId())
            .distinct()
            .toList();
        if (!overlappedLeaseIds.isEmpty()) {
            throw new BusinessException("以下租约在该周期已存在重叠的租金应收项: " + overlappedLeaseIds);
        }

        List<Long> receivableIds = new ArrayList<>();
        for (RentGenerationPlan plan : plans) {
            ReceivableItemEntity entity = new ReceivableItemEntity();
            entity.setLeaseId(plan.lease().getId());
            entity.setTenantId(plan.lease().getTenantId());
            entity.setRoomId(plan.lease().getRoomId());
            entity.setItemType("RENT");
            entity.setPeriodStartDate(plan.periodStartDate());
            entity.setPeriodEndDate(plan.periodEndDate());
            entity.setDueDate(dueDate);
            entity.setAmountDue(plan.amountDue());
            entity.setAmountPaid(BigDecimal.ZERO);
            entity.setStatus("UNPAID");
            entity.setIsVoid(0);
            entity.setSourceType("SYSTEM");
            entity.setRemark(buildRentReceivableRemark(plan.periodStartDate(), plan.periodEndDate()));
            receivableItemMapper.insert(entity);
            operationLogService.log("RECEIVABLE", entity.getId(), "GENERATE_RENT", null, entity);
            receivableIds.add(entity.getId());
        }

        return mapReceivables(receivableItemMapper.selectBatchIds(receivableIds));
    }

    @Transactional
    public List<ReceivableItemResponse> generateUtilityReceivables(List<Long> readingIds, LocalDate dueDate) {
        if (readingIds == null || readingIds.isEmpty()) {
            throw new BusinessException("抄表记录不能为空");
        }
        if (dueDate == null) {
            throw new BusinessException("应缴日期不能为空");
        }

        List<Long> distinctReadingIds = readingIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (distinctReadingIds.isEmpty()) {
            throw new BusinessException("抄表记录不能为空");
        }

        Map<Long, MeterReadingEntity> readingMap = meterReadingMapper.selectBatchIds(distinctReadingIds)
            .stream()
            .collect(Collectors.toMap(MeterReadingEntity::getId, Function.identity()));
        List<MeterReadingEntity> readings = distinctReadingIds.stream()
            .map(readingId -> {
                MeterReadingEntity reading = readingMap.get(readingId);
                if (reading == null) {
                    throw new BusinessException("抄表记录不存在: " + readingId);
                }
                managementScopeService.getAccessibleRoom(reading.getRoomId());
                return reading;
            })
            .toList();

        List<Long> generatedReadingIds = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
                .in(ReceivableItemEntity::getSourceType, List.of("SYSTEM", "CHECKOUT"))
                .in(ReceivableItemEntity::getItemType, List.of("WATER", "ELECTRIC"))
                .in(ReceivableItemEntity::getSourceId, distinctReadingIds)
                .eq(ReceivableItemEntity::getIsVoid, 0))
            .stream()
            .map(ReceivableItemEntity::getSourceId)
            .distinct()
            .sorted()
            .toList();
        if (!generatedReadingIds.isEmpty()) {
            throw new BusinessException("以下抄表记录已生成应收项: " + generatedReadingIds);
        }

        Map<Long, LeaseEntity> leaseMap = leaseMapper.selectBatchIds(readings.stream().map(MeterReadingEntity::getLeaseId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(LeaseEntity::getId, Function.identity()));

        List<Long> receivableIds = readings.stream()
            .map(reading -> createUtilityReceivable(reading, dueDate, leaseMap))
            .toList();

        return mapReceivables(receivableItemMapper.selectBatchIds(receivableIds));
    }

    public List<PaymentRecordResponse> listPayments(Long receivableId) {
        getById(receivableId);
        return paymentRecordMapper.selectList(new LambdaQueryWrapper<PaymentRecordEntity>()
                .eq(PaymentRecordEntity::getReceivableItemId, receivableId)
                .orderByDesc(PaymentRecordEntity::getPayDate)
                .orderByDesc(PaymentRecordEntity::getId))
            .stream()
            .map(this::toPaymentRecordResponse)
            .toList();
    }

    public List<PaymentRecordResponse> listPaymentsCurrentTenant(Long receivableId) {
        TenantEntity tenant = getCurrentTenant();
        ReceivableItemEntity entity = getById(receivableId);
        if (!tenant.getId().equals(entity.getTenantId())) {
            throw new BusinessException(403, "无权限查看该账单缴费记录");
        }
        return listPayments(receivableId);
    }

    public void refreshPaidStatus(ReceivableItemEntity entity, BigDecimal newAmountPaid) {
        entity.setAmountPaid(newAmountPaid);
        entity.setStatus(calculateStatus(entity.getAmountDue(), newAmountPaid));
        receivableItemMapper.updateById(entity);
    }

    public List<ReceivableItemResponse> listOverdue(int limit) {
        int normalizedLimit = limit <= 0 ? 10 : limit;
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        if (managementScopeService.isLandlord() && (scopedRoomIds == null || scopedRoomIds.isEmpty())) {
            return List.of();
        }
        List<ReceivableItemEntity> list = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
            .in(scopedRoomIds != null, ReceivableItemEntity::getRoomId, scopedRoomIds)
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .lt(ReceivableItemEntity::getDueDate, LocalDate.now())
            .ne(ReceivableItemEntity::getStatus, "PAID")
            .orderByAsc(ReceivableItemEntity::getDueDate)
            .orderByAsc(ReceivableItemEntity::getId)
            .last("limit " + normalizedLimit));
        return mapReceivables(list);
    }

    public ReceivableItemEntity getById(Long receivableId) {
        return managementScopeService.getAccessibleReceivable(receivableId);
    }

    public ReceivableItemEntity getByIdForUpdate(Long receivableId) {
        ReceivableItemEntity entity = receivableItemMapper.selectOne(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getId, receivableId)
            .last("for update"));
        if (entity == null) {
            throw new BusinessException("应收项不存在");
        }
        managementScopeService.getAccessibleRoom(entity.getRoomId());
        return entity;
    }

    private Page<ReceivableItemEntity> buildPage(ReceivablePageQuery query, Long fixedTenantId) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        if (managementScopeService.isLandlord() && (scopedRoomIds == null || scopedRoomIds.isEmpty())) {
            return new Page<>(pageNum, pageSize);
        }

        List<Long> scopedLeaseIds = resolveScopedLeaseIds(query, fixedTenantId, scopedRoomIds);
        if (scopedLeaseIds.isEmpty()) {
            return new Page<>(pageNum, pageSize);
        }

        LambdaQueryWrapper<ReceivableItemEntity> wrapper = new LambdaQueryWrapper<ReceivableItemEntity>()
            .in(ReceivableItemEntity::getLeaseId, scopedLeaseIds)
            .eq(StringUtils.hasText(query.getItemType()), ReceivableItemEntity::getItemType, query.getItemType())
            .eq(StringUtils.hasText(query.getStatus()), ReceivableItemEntity::getStatus, query.getStatus())
            .ge(query.getStartDate() != null, ReceivableItemEntity::getDueDate, query.getStartDate())
            .le(query.getEndDate() != null, ReceivableItemEntity::getDueDate, query.getEndDate())
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .orderByDesc(ReceivableItemEntity::getDueDate)
            .orderByDesc(ReceivableItemEntity::getId);

        Boolean isOverdue = query.resolveIsOverdue();
        if (isOverdue != null) {
            if (isOverdue) {
                wrapper.lt(ReceivableItemEntity::getDueDate, LocalDate.now())
                    .ne(ReceivableItemEntity::getStatus, "PAID");
            } else {
                wrapper.and(q -> q
                    .ge(ReceivableItemEntity::getDueDate, LocalDate.now())
                    .or()
                    .eq(ReceivableItemEntity::getStatus, "PAID"));
            }
        }

        return receivableItemMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    private List<ReceivableItemResponse> mapReceivables(List<ReceivableItemEntity> entities) {
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, LeaseEntity> leaseMap = leaseMapper.selectBatchIds(entities.stream().map(ReceivableItemEntity::getLeaseId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(LeaseEntity::getId, Function.identity()));

        Map<Long, TenantEntity> tenantMap = tenantMapper.selectBatchIds(entities.stream().map(ReceivableItemEntity::getTenantId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(TenantEntity::getId, Function.identity()));

        Map<Long, RoomEntity> roomMap = roomMapper.selectBatchIds(entities.stream().map(ReceivableItemEntity::getRoomId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(RoomEntity::getId, Function.identity()));

        Map<Long, PropertyEntity> propertyMap = propertyMapper.selectBatchIds(
                roomMap.values().stream().map(RoomEntity::getPropertyId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(PropertyEntity::getId, Function.identity()));

        return entities.stream()
            .map(entity -> {
                TenantEntity tenant = tenantMap.get(entity.getTenantId());
                RoomEntity room = roomMap.get(entity.getRoomId());
                PropertyEntity property = room == null ? null : propertyMap.get(room.getPropertyId());
                BigDecimal remaining = entity.getAmountDue().subtract(entity.getAmountPaid());
                boolean isOverdue = entity.getDueDate() != null
                    && entity.getDueDate().isBefore(LocalDate.now())
                    && !"PAID".equals(entity.getStatus())
                    && entity.getIsVoid() != 1;

                return new ReceivableItemResponse(
                    entity.getId(),
                    entity.getLeaseId(),
                    leaseMap.containsKey(entity.getLeaseId()) ? defaultString(leaseMap.get(entity.getLeaseId()).getStatus()) : "",
                    entity.getTenantId(),
                    tenant == null ? "" : tenant.getName(),
                    tenant == null ? "" : tenant.getPhone(),
                    entity.getRoomId(),
                    room == null ? "" : room.getRoomNo(),
                    room == null ? null : room.getPropertyId(),
                    property == null ? "" : property.getName(),
                    entity.getItemType(),
                    toDateString(entity.getPeriodStartDate()),
                    toDateString(entity.getPeriodEndDate()),
                    toDateString(entity.getDueDate()),
                    toDecimalString(entity.getAmountDue()),
                    toDecimalString(entity.getAmountPaid()),
                    toDecimalString(remaining),
                    entity.getStatus(),
                    isOverdue,
                    entity.getIsVoid() == 1,
                    entity.getSourceType(),
                    entity.getRemark()
                );
            })
            .toList();
    }

    private List<Long> resolveScopedLeaseIds(ReceivablePageQuery query, Long fixedTenantId, List<Long> scopedRoomIds) {
        return leaseMapper.selectList(new LambdaQueryWrapper<LeaseEntity>()
                .in(scopedRoomIds != null, LeaseEntity::getRoomId, scopedRoomIds)
                .eq(fixedTenantId != null, LeaseEntity::getTenantId, fixedTenantId)
                .eq(query.getTenantId() != null && fixedTenantId == null, LeaseEntity::getTenantId, query.getTenantId())
                .eq(query.getRoomId() != null, LeaseEntity::getRoomId, query.getRoomId())
                .eq(query.getLeaseId() != null, LeaseEntity::getId, query.getLeaseId())
                .in(!Boolean.TRUE.equals(query.getIncludeHistory()), LeaseEntity::getStatus, CURRENT_LEASE_STATUSES))
            .stream()
            .map(LeaseEntity::getId)
            .toList();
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

    private void validateCreateRequest(ReceivableUpsertRequest request) {
        if (request.getPeriodStartDate().isAfter(request.getPeriodEndDate())) {
            throw new BusinessException("费用开始日期不能晚于结束日期");
        }
        if (request.getAmountDue().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("应缴金额不能小于 0");
        }
        if (!SUPPORTED_ITEM_TYPES.contains(request.getItemType())) {
            throw new BusinessException("费用类型仅支持 RENT、WATER、ELECTRIC");
        }

        LeaseEntity lease = leaseMapper.selectById(request.getLeaseId());
        if (lease == null) {
            throw new BusinessException("租约不存在");
        }
        managementScopeService.getAccessibleRoom(lease.getRoomId());
        if (!lease.getTenantId().equals(request.getTenantId()) || !lease.getRoomId().equals(request.getRoomId())) {
            throw new BusinessException("租约、租客和房间信息不匹配");
        }

        LocalDate leaseEffectiveEndDate = resolveLeaseEffectiveEndDate(lease);
        if (request.getPeriodStartDate().isBefore(lease.getLeaseStartDate())
            || request.getPeriodEndDate().isAfter(leaseEffectiveEndDate)) {
            throw new BusinessException("费用周期必须落在租约有效期内");
        }

        ReceivableItemEntity duplicated = receivableItemMapper.selectOne(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getLeaseId, request.getLeaseId())
            .eq(ReceivableItemEntity::getItemType, request.getItemType())
            .eq(ReceivableItemEntity::getPeriodStartDate, request.getPeriodStartDate())
            .eq(ReceivableItemEntity::getPeriodEndDate, request.getPeriodEndDate())
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .last("limit 1"));
        if (duplicated != null) {
            throw new BusinessException("相同租约、费用类型和周期的应收项已存在");
        }

        validateNoOverlappingReceivable(
            request.getLeaseId(),
            request.getItemType(),
            request.getPeriodStartDate(),
            request.getPeriodEndDate(),
            null
        );
    }

    private boolean hasPayments(Long receivableId) {
        Long count = paymentRecordMapper.selectCount(new LambdaQueryWrapper<PaymentRecordEntity>()
            .eq(PaymentRecordEntity::getReceivableItemId, receivableId));
        return count != null && count > 0;
    }

    private String calculateStatus(BigDecimal amountDue, BigDecimal amountPaid) {
        if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
            return "UNPAID";
        }
        if (amountPaid.compareTo(amountDue) >= 0) {
            return "PAID";
        }
        return "PARTIAL";
    }

    private PaymentRecordResponse toPaymentRecordResponse(PaymentRecordEntity entity) {
        return new PaymentRecordResponse(
            entity.getId(),
            entity.getReceivableItemId(),
            entity.getPayDate() == null ? "" : entity.getPayDate().toString(),
            toDecimalString(entity.getPayAmount()),
            entity.getPayMethod(),
            entity.getRemark(),
            entity.getCreatedBy()
        );
    }

    private String toDateString(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private String toDecimalString(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private Long createUtilityReceivable(MeterReadingEntity reading, LocalDate dueDate, Map<Long, LeaseEntity> leaseMap) {
        LeaseEntity lease = leaseMap.get(reading.getLeaseId());
        if (lease == null) {
            throw new BusinessException("抄表记录关联的租约不存在: " + reading.getLeaseId());
        }

        ReceivableItemEntity entity = new ReceivableItemEntity();
        entity.setLeaseId(reading.getLeaseId());
        entity.setTenantId(lease.getTenantId());
        entity.setRoomId(reading.getRoomId());
        entity.setItemType(reading.getType());
        entity.setPeriodStartDate(reading.getReadingDate());
        entity.setPeriodEndDate(reading.getReadingDate());
        entity.setDueDate(dueDate);
        entity.setAmountDue(reading.getTotalAmount());
        entity.setAmountPaid(BigDecimal.ZERO);
        entity.setStatus("UNPAID");
        entity.setIsVoid(0);
        entity.setSourceType("SYSTEM");
        entity.setSourceId(reading.getId());
        entity.setRemark(buildUtilityReceivableRemark(reading));
        receivableItemMapper.insert(entity);
        operationLogService.log("RECEIVABLE", entity.getId(), "GENERATE_UTILITY", null, entity);
        return entity.getId();
    }

    private String buildUtilityReceivableRemark(MeterReadingEntity reading) {
        String typeLabel = "WATER".equals(reading.getType()) ? "水费" : "电费";
        if (StringUtils.hasText(reading.getRemark())) {
            return typeLabel + "抄表出账：" + reading.getRemark();
        }
        return typeLabel + "抄表出账（" + reading.getReadingDate() + "）";
    }

    private String buildRentReceivableRemark(LocalDate periodStartDate, LocalDate periodEndDate) {
        return "租金出账（" + periodStartDate + " ~ " + periodEndDate + "）";
    }

    private LocalDate resolveLeaseEffectiveEndDate(LeaseEntity lease) {
        if (lease.getCheckoutDate() != null && lease.getCheckoutDate().isBefore(lease.getLeaseEndDate())) {
            return lease.getCheckoutDate();
        }
        return lease.getLeaseEndDate();
    }

    private void validateNoOverlappingReceivable(
        Long leaseId,
        String itemType,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        Long excludedReceivableId
    ) {
        ReceivableItemEntity overlapped = receivableItemMapper.selectOne(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getLeaseId, leaseId)
            .eq(ReceivableItemEntity::getItemType, itemType)
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .ne(excludedReceivableId != null, ReceivableItemEntity::getId, excludedReceivableId)
            .le(ReceivableItemEntity::getPeriodStartDate, periodEndDate)
            .ge(ReceivableItemEntity::getPeriodEndDate, periodStartDate)
            .last("limit 1"));
        if (overlapped != null) {
            throw new BusinessException("同一租约、费用类型下不允许存在重叠周期的应收项");
        }
    }

    private boolean periodsOverlap(
        LocalDate existingStartDate,
        LocalDate existingEndDate,
        LocalDate targetStartDate,
        LocalDate targetEndDate
    ) {
        return !existingStartDate.isAfter(targetEndDate) && !existingEndDate.isBefore(targetStartDate);
    }

    private record RentGenerationPlan(
        LeaseEntity lease,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        BigDecimal amountDue
    ) {
    }
}
