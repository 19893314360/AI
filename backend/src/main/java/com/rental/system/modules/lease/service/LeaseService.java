package com.rental.system.modules.lease.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.common.util.RentAmountCalculator;
import com.rental.system.modules.auth.entity.UserEntity;
import com.rental.system.modules.auth.mapper.UserMapper;
import com.rental.system.modules.lease.dto.LeaseCheckoutConfirmRequest;
import com.rental.system.modules.lease.dto.LeaseCheckoutPreviewRequest;
import com.rental.system.modules.lease.dto.LeaseCheckoutPreviewResponse;
import com.rental.system.modules.lease.dto.LeaseItemResponse;
import com.rental.system.modules.lease.dto.LeasePageQuery;
import com.rental.system.modules.lease.dto.TenantCurrentLeaseResponse;
import com.rental.system.modules.lease.dto.LeaseUpsertRequest;
import com.rental.system.modules.lease.entity.LeaseCheckoutSettlementEntity;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseCheckoutSettlementMapper;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.payment.entity.PaymentRecordEntity;
import com.rental.system.modules.payment.mapper.PaymentRecordMapper;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.tenant.entity.TenantEntity;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import com.rental.system.modules.utility.entity.MeterReadingEntity;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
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
public class LeaseService {

    private static final List<String> OCCUPIED_RELATED_STATUSES = List.of("ACTIVE", "PENDING");
    private static final List<String> CURRENT_PAGE_STATUSES = List.of("PENDING", "ACTIVE");
    private static final List<String> HISTORY_PAGE_STATUSES = List.of("ENDED", "TERMINATED");
    private static final List<String> SUPPORTED_RENT_MODES = List.of("YEAR", "MONTH", "DAY");
    private static final String ITEM_TYPE_RENT = "RENT";
    private static final String ITEM_TYPE_WATER = "WATER";
    private static final String ITEM_TYPE_ELECTRIC = "ELECTRIC";
    private static final String CHECKOUT_VOID_REASON = "退租后自动作废";
    private static final String CHECKOUT_ADJUST_REMARK = "退租结算调整";

    private final LeaseMapper leaseMapper;
    private final LeaseCheckoutSettlementMapper leaseCheckoutSettlementMapper;
    private final UserMapper userMapper;
    private final RoomMapper roomMapper;
    private final TenantMapper tenantMapper;
    private final PropertyMapper propertyMapper;
    private final MeterReadingMapper meterReadingMapper;
    private final ReceivableItemMapper receivableItemMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final ManagementScopeService managementScopeService;
    private final OperationLogService operationLogService;

    public LeaseService(
        LeaseMapper leaseMapper,
        LeaseCheckoutSettlementMapper leaseCheckoutSettlementMapper,
        UserMapper userMapper,
        RoomMapper roomMapper,
        TenantMapper tenantMapper,
        PropertyMapper propertyMapper,
        MeterReadingMapper meterReadingMapper,
        ReceivableItemMapper receivableItemMapper,
        PaymentRecordMapper paymentRecordMapper,
        ManagementScopeService managementScopeService,
        OperationLogService operationLogService
    ) {
        this.leaseMapper = leaseMapper;
        this.leaseCheckoutSettlementMapper = leaseCheckoutSettlementMapper;
        this.userMapper = userMapper;
        this.roomMapper = roomMapper;
        this.tenantMapper = tenantMapper;
        this.propertyMapper = propertyMapper;
        this.meterReadingMapper = meterReadingMapper;
        this.receivableItemMapper = receivableItemMapper;
        this.paymentRecordMapper = paymentRecordMapper;
        this.managementScopeService = managementScopeService;
        this.operationLogService = operationLogService;
    }

    public PageResponse<LeaseItemResponse> page(LeasePageQuery query) {
        Page<LeaseEntity> page = buildPage(query);
        List<LeaseItemResponse> list = mapLeases(page.getRecords());
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), list);
    }

    public LeaseItemResponse detail(Long leaseId) {
        LeaseEntity lease = getById(leaseId);
        return mapLeases(List.of(lease)).stream().findFirst().orElseThrow();
    }

    public TenantCurrentLeaseResponse getCurrentTenantLease() {
        Long userId = SecurityUtils.getCurrentUser().id();
        TenantEntity tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TenantEntity>()
            .eq(TenantEntity::getUserId, userId)
            .last("limit 1"));
        if (tenant == null) {
            throw new BusinessException(403, "当前账号未绑定租客信息");
        }

        LeaseEntity lease = leaseMapper.selectOne(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getTenantId, tenant.getId())
            .in(LeaseEntity::getStatus, CURRENT_PAGE_STATUSES)
            .orderByAsc(LeaseEntity::getStatus)
            .orderByAsc(LeaseEntity::getLeaseEndDate)
            .orderByDesc(LeaseEntity::getId)
            .last("limit 1"));
        if (lease == null) {
            return null;
        }

        RoomEntity room = roomMapper.selectById(lease.getRoomId());
        PropertyEntity property = room == null ? null : propertyMapper.selectById(room.getPropertyId());

        return new TenantCurrentLeaseResponse(
            lease.getId(),
            lease.getRoomId(),
            room == null ? "" : defaultString(room.getRoomNo()),
            room == null ? "" : defaultString(room.getRoomType()),
            room == null ? "" : toDecimalString(room.getArea()),
            room == null ? "" : defaultString(room.getCoverImageUrl()),
            room == null ? null : room.getPropertyId(),
            property == null ? "" : defaultString(property.getName()),
            property == null ? "" : defaultString(property.getAddress()),
            toDateString(lease.getLeaseStartDate()),
            toDateString(lease.getLeaseEndDate()),
            lease.getAgreedRentMode(),
            toDecimalString(lease.getAgreedRentAmount()),
            toDecimalString(lease.getDepositAmount()),
            lease.getRentDueDay(),
            lease.getStatus(),
            toDateString(lease.getCheckoutDate()),
            defaultString(lease.getRemark())
        );
    }

    public List<LeaseItemResponse> listExpiring(int days, int limit) {
        int normalizedDays = days <= 0 ? 30 : days;
        int normalizedLimit = limit <= 0 ? 10 : limit;
        List<Long> scopedRoomIds = managementScopeService.listScopedRoomIds();
        if (managementScopeService.isLandlord() && scopedRoomIds.isEmpty()) {
            return List.of();
        }
        List<LeaseEntity> leases = leaseMapper.selectList(new LambdaQueryWrapper<LeaseEntity>()
            .in(managementScopeService.isLandlord(), LeaseEntity::getRoomId, scopedRoomIds)
            .in(LeaseEntity::getStatus, List.of("ACTIVE", "PENDING"))
            .ge(LeaseEntity::getLeaseEndDate, LocalDate.now())
            .le(LeaseEntity::getLeaseEndDate, LocalDate.now().plusDays(normalizedDays))
            .orderByAsc(LeaseEntity::getLeaseEndDate)
            .orderByAsc(LeaseEntity::getId)
            .last("limit " + normalizedLimit));
        return mapLeases(leases);
    }

    public LeaseItemResponse create(LeaseUpsertRequest request) {
        validateRequest(request, null);

        LeaseEntity entity = new LeaseEntity();
        fillLease(entity, request);
        leaseMapper.insert(entity);
        syncRoomStatus(entity.getRoomId());
        operationLogService.log("LEASE", entity.getId(), "CREATE", null, entity);
        return detail(entity.getId());
    }

    public LeaseItemResponse update(Long leaseId, LeaseUpsertRequest request) {
        LeaseEntity entity = getById(leaseId);
        if (HISTORY_PAGE_STATUSES.contains(entity.getStatus())) {
            throw new BusinessException("历史租约不允许编辑");
        }
        if (!Objects.equals(entity.getRoomId(), request.getRoomId())) {
            throw new BusinessException("租约编辑不允许直接更换房间");
        }
        if (!Objects.equals(entity.getTenantId(), request.getTenantId())) {
            throw new BusinessException("租约编辑不允许直接更换租客");
        }

        validateRequest(request, leaseId);

        String beforeJson = operationLogService.snapshot(entity);
        fillLease(entity, request);
        leaseMapper.updateById(entity);
        syncRoomStatus(entity.getRoomId());
        operationLogService.logSnapshot("LEASE", entity.getId(), "UPDATE", beforeJson, operationLogService.snapshot(entity));
        return detail(leaseId);
    }

    @Transactional
    public void delete(Long leaseId) {
        LeaseEntity lease = getById(leaseId);
        String beforeJson = operationLogService.snapshot(lease);

        Long settlementCount = leaseCheckoutSettlementMapper.selectCount(new LambdaQueryWrapper<LeaseCheckoutSettlementEntity>()
            .eq(LeaseCheckoutSettlementEntity::getLeaseId, leaseId));
        if (settlementCount != null && settlementCount > 0) {
            throw new BusinessException("该租约已有关联退租结算，不能删除");
        }

        Long readingCount = meterReadingMapper.selectCount(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getLeaseId, leaseId));
        if (readingCount != null && readingCount > 0) {
            throw new BusinessException("该租约已有关联抄表记录，不能删除");
        }

        Long receivableCount = receivableItemMapper.selectCount(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getLeaseId, leaseId));
        if (receivableCount != null && receivableCount > 0) {
            throw new BusinessException("该租约已有关联应收项，不能删除");
        }

        Long roomId = lease.getRoomId();
        leaseMapper.deleteById(leaseId);
        syncRoomStatus(roomId);
        operationLogService.logSnapshot("LEASE", leaseId, "DELETE", beforeJson, null);
    }

    public LeaseCheckoutPreviewResponse previewCheckout(Long leaseId, LeaseCheckoutPreviewRequest request) {
        LeaseEntity lease = getCheckoutAllowedLease(leaseId);
        BigDecimal depositDeductAmount = normalizeDepositDeductAmount(lease, request.getDepositDeductAmount());
        CheckoutPlan plan = buildCheckoutPlan(lease, request.getCheckoutDate(), depositDeductAmount);
        return toCheckoutPreviewResponse(
            null,
            leaseId,
            request.getCheckoutDate(),
            plan.actualStayDays(),
            plan.rentAmount(),
            plan.waterAmount(),
            plan.electricAmount(),
            lease.getDepositAmount() == null ? BigDecimal.ZERO : lease.getDepositAmount(),
            depositDeductAmount,
            plan.finalAmount(),
            null,
            false
        );
    }

    @Transactional
    public LeaseCheckoutPreviewResponse confirmCheckout(Long leaseId, LeaseCheckoutConfirmRequest request) {
        LeaseEntity lease = getCheckoutAllowedLease(leaseId);
        String beforeLeaseJson = operationLogService.snapshot(lease);

        LeaseCheckoutSettlementEntity existing = leaseCheckoutSettlementMapper.selectOne(new LambdaQueryWrapper<LeaseCheckoutSettlementEntity>()
            .eq(LeaseCheckoutSettlementEntity::getLeaseId, leaseId)
            .last("limit 1"));
        if (existing != null) {
            throw new BusinessException("该租约已完成退租结算");
        }

        BigDecimal depositDeductAmount = normalizeDepositDeductAmount(lease, request.getDepositDeductAmount());
        BigDecimal depositAmount = lease.getDepositAmount() == null ? BigDecimal.ZERO : lease.getDepositAmount();
        CheckoutPlan plan = buildCheckoutPlan(lease, request.getCheckoutDate(), depositDeductAmount);

        LeaseCheckoutSettlementEntity settlement = new LeaseCheckoutSettlementEntity();
        settlement.setLeaseId(leaseId);
        settlement.setCheckoutDate(request.getCheckoutDate());
        settlement.setActualStayDays(plan.actualStayDays());
        settlement.setRentAmount(plan.rentAmount());
        settlement.setWaterAmount(plan.waterAmount());
        settlement.setElectricAmount(plan.electricAmount());
        settlement.setDepositAmount(depositAmount);
        settlement.setDepositDeductAmount(depositDeductAmount);
        settlement.setFinalAmount(plan.finalAmount());
        settlement.setRemark(request.getRemark());
        leaseCheckoutSettlementMapper.insert(settlement);
        operationLogService.log("LEASE_CHECKOUT_SETTLEMENT", settlement.getId(), "CREATE", null, settlement);

        applyCheckoutPlan(plan);

        lease.setCheckoutDate(request.getCheckoutDate());
        lease.setStatus(request.getCheckoutDate().isBefore(lease.getLeaseEndDate()) ? "TERMINATED" : "ENDED");
        if (StringUtils.hasText(request.getRemark())) {
            lease.setRemark(request.getRemark());
        }
        leaseMapper.updateById(lease);
        syncRoomStatus(lease.getRoomId());
        operationLogService.logSnapshot("LEASE", lease.getId(), "CHECKOUT_CONFIRM", beforeLeaseJson, operationLogService.snapshot(lease));

        return toCheckoutPreviewResponse(
            settlement.getId(),
            leaseId,
            request.getCheckoutDate(),
            plan.actualStayDays(),
            plan.rentAmount(),
            plan.waterAmount(),
            plan.electricAmount(),
            depositAmount,
            depositDeductAmount,
            plan.finalAmount(),
            request.getRemark(),
            true
        );
    }

    private Page<LeaseEntity> buildPage(LeasePageQuery query) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();

        List<Long> roomIdsByProperty = null;
        if (query.getPropertyId() != null) {
            managementScopeService.getAccessibleProperty(query.getPropertyId());
            roomIdsByProperty = roomMapper.selectList(new LambdaQueryWrapper<RoomEntity>()
                    .eq(RoomEntity::getPropertyId, query.getPropertyId()))
                .stream()
                .map(RoomEntity::getId)
                .toList();

            if (roomIdsByProperty.isEmpty()) {
                return new Page<>(pageNum, pageSize);
            }
        }

        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        if (managementScopeService.isLandlord() && (scopedRoomIds == null || scopedRoomIds.isEmpty())) {
            return new Page<>(pageNum, pageSize);
        }
        if (scopedRoomIds != null && roomIdsByProperty != null) {
            scopedRoomIds = scopedRoomIds.stream().filter(roomIdsByProperty::contains).toList();
            if (scopedRoomIds.isEmpty()) {
                return new Page<>(pageNum, pageSize);
            }
        }

        List<String> scopedStatuses = Boolean.TRUE.equals(query.getHistory()) ? HISTORY_PAGE_STATUSES : CURRENT_PAGE_STATUSES;
        if (StringUtils.hasText(query.getStatus()) && !scopedStatuses.contains(query.getStatus())) {
            return new Page<>(pageNum, pageSize);
        }

        LambdaQueryWrapper<LeaseEntity> wrapper = new LambdaQueryWrapper<LeaseEntity>()
            .in(scopedRoomIds != null, LeaseEntity::getRoomId, scopedRoomIds)
            .eq(query.getRoomId() != null, LeaseEntity::getRoomId, query.getRoomId())
            .eq(query.getTenantId() != null, LeaseEntity::getTenantId, query.getTenantId())
            .in(LeaseEntity::getStatus, scopedStatuses)
            .eq(StringUtils.hasText(query.getStatus()), LeaseEntity::getStatus, query.getStatus())
            .in(roomIdsByProperty != null && scopedRoomIds == null, LeaseEntity::getRoomId, roomIdsByProperty)
            .orderByDesc(LeaseEntity::getId);

        return leaseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    private List<LeaseItemResponse> mapLeases(List<LeaseEntity> leases) {
        if (leases.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, RoomEntity> roomMap = roomMapper.selectBatchIds(leases.stream().map(LeaseEntity::getRoomId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(RoomEntity::getId, Function.identity()));

        Map<Long, TenantEntity> tenantMap = tenantMapper.selectBatchIds(leases.stream().map(LeaseEntity::getTenantId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(TenantEntity::getId, Function.identity()));

        Map<Long, UserEntity> tenantUserMap = userMapper.selectBatchIds(tenantMap.values().stream()
                .map(TenantEntity::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList())
            .stream()
            .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        Map<Long, PropertyEntity> propertyMap = propertyMapper.selectBatchIds(roomMap.values().stream().map(RoomEntity::getPropertyId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(PropertyEntity::getId, Function.identity()));

        return leases.stream()
            .map(lease -> {
                RoomEntity room = roomMap.get(lease.getRoomId());
                TenantEntity tenant = tenantMap.get(lease.getTenantId());
                UserEntity tenantUser = tenant == null || tenant.getUserId() == null ? null : tenantUserMap.get(tenant.getUserId());
                PropertyEntity property = room == null ? null : propertyMap.get(room.getPropertyId());

                return new LeaseItemResponse(
                    lease.getId(),
                    lease.getRoomId(),
                    room == null ? "" : room.getRoomNo(),
                    room == null ? null : room.getPropertyId(),
                    property == null ? "" : property.getName(),
                    lease.getTenantId(),
                    tenant == null ? "" : tenant.getName(),
                    tenantUser == null ? "" : defaultString(tenantUser.getUsername()),
                    tenant == null ? "" : tenant.getPhone(),
                    toDateString(lease.getLeaseStartDate()),
                    toDateString(lease.getLeaseEndDate()),
                    lease.getAgreedRentMode(),
                    toDecimalString(lease.getAgreedRentAmount()),
                    toDecimalString(lease.getDepositAmount()),
                    lease.getRentDueDay(),
                    lease.getStatus(),
                    toDateString(lease.getCheckoutDate()),
                    lease.getRemark()
                );
            })
            .toList();
    }

    private LeaseEntity getById(Long leaseId) {
        return managementScopeService.getAccessibleLease(leaseId);
    }

    private void validateRequest(LeaseUpsertRequest request, Long excludedLeaseId) {
        validateMutableLeaseStatus(request);

        if (request.getLeaseStartDate().isAfter(request.getLeaseEndDate())) {
            throw new BusinessException("起租日期不能晚于到期日期");
        }
        if (!SUPPORTED_RENT_MODES.contains(request.getAgreedRentMode())) {
            throw new BusinessException("成交计费方式仅支持 YEAR、MONTH、DAY");
        }
        if (request.getAgreedRentAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("成交租金不能小于 0");
        }
        if (request.getDepositAmount() != null && request.getDepositAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("押金不能小于 0");
        }
        if (request.getRentDueDay() != null && (request.getRentDueDay() < 1 || request.getRentDueDay() > 31)) {
            throw new BusinessException("常规缴费日必须在 1 到 31 之间");
        }

        managementScopeService.getAccessibleRoom(request.getRoomId());

        if (tenantMapper.selectById(request.getTenantId()) == null) {
            throw new BusinessException("租客不存在");
        }

        LeaseEntity conflict = leaseMapper.selectOne(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, request.getRoomId())
            .in(LeaseEntity::getStatus, OCCUPIED_RELATED_STATUSES)
            .ne(excludedLeaseId != null, LeaseEntity::getId, excludedLeaseId)
            .le(LeaseEntity::getLeaseStartDate, request.getLeaseEndDate())
            .ge(LeaseEntity::getLeaseEndDate, request.getLeaseStartDate())
            .last("limit 1"));

        if (conflict != null) {
            throw new BusinessException("该房间在所选时间段内已存在生效中的租约");
        }
    }

    private void fillLease(LeaseEntity entity, LeaseUpsertRequest request) {
        entity.setRoomId(request.getRoomId());
        entity.setTenantId(request.getTenantId());
        entity.setLeaseStartDate(request.getLeaseStartDate());
        entity.setLeaseEndDate(request.getLeaseEndDate());
        entity.setAgreedRentMode(request.getAgreedRentMode());
        entity.setAgreedRentAmount(request.getAgreedRentAmount());
        entity.setDepositAmount(request.getDepositAmount() == null ? BigDecimal.ZERO : request.getDepositAmount());
        entity.setRentDueDay(request.getRentDueDay());
        entity.setStatus(request.getStatus());
        entity.setCheckoutDate(null);
        entity.setRemark(request.getRemark());
    }

    private void syncRoomStatus(Long roomId) {
        if (roomId == null) {
            return;
        }

        RoomEntity room = roomMapper.selectById(roomId);
        if (room == null) {
            return;
        }

        Long activeCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, roomId)
            .eq(LeaseEntity::getStatus, "ACTIVE"));

        String targetStatus;
        if (activeCount != null && activeCount > 0) {
            targetStatus = "OCCUPIED";
        } else {
            Long pendingCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
                .eq(LeaseEntity::getRoomId, roomId)
                .eq(LeaseEntity::getStatus, "PENDING"));
            targetStatus = pendingCount != null && pendingCount > 0 ? "RESERVED" : "VACANT";
        }

        room.setStatus(targetStatus);
        roomMapper.updateById(room);
    }

    private LeaseEntity getCheckoutAllowedLease(Long leaseId) {
        LeaseEntity lease = getById(leaseId);
        if (!"ACTIVE".equals(lease.getStatus())) {
            throw new BusinessException("只有生效中的租约才允许退租结算");
        }
        return lease;
    }

    private CheckoutPlan buildCheckoutPlan(LeaseEntity lease, LocalDate checkoutDate, BigDecimal depositDeductAmount) {
        validateCheckoutDate(lease, checkoutDate);

        List<ReceivableItemEntity> allReceivables = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getLeaseId, lease.getId())
            .orderByAsc(ReceivableItemEntity::getPeriodStartDate)
            .orderByAsc(ReceivableItemEntity::getId));
        List<ReceivableItemEntity> activeReceivables = allReceivables.stream()
            .filter(item -> item.getIsVoid() == null || item.getIsVoid() != 1)
            .toList();

        Set<Long> receivableIdsToVoid = new LinkedHashSet<>();
        List<ReceivableAdjustment> adjustments = new ArrayList<>();

        BigDecimal rentAmount = resolveRentSettlementAmount(lease, checkoutDate, activeReceivables, receivableIdsToVoid, adjustments);
        BigDecimal waterAmount = resolveUtilitySettlementAmount(lease, checkoutDate, ITEM_TYPE_WATER, activeReceivables, receivableIdsToVoid);
        BigDecimal electricAmount = resolveUtilitySettlementAmount(lease, checkoutDate, ITEM_TYPE_ELECTRIC, activeReceivables, receivableIdsToVoid);

        int actualStayDays = Math.toIntExact(ChronoUnit.DAYS.between(lease.getLeaseStartDate(), checkoutDate) + 1);
        BigDecimal finalAmount = rentAmount.add(waterAmount)
            .add(electricAmount)
            .subtract(depositDeductAmount)
            .setScale(2, RoundingMode.HALF_UP);

        return new CheckoutPlan(
            actualStayDays,
            rentAmount,
            waterAmount,
            electricAmount,
            finalAmount,
            List.copyOf(receivableIdsToVoid),
            List.copyOf(adjustments)
        );
    }

    private BigDecimal resolveRentSettlementAmount(
        LeaseEntity lease,
        LocalDate checkoutDate,
        List<ReceivableItemEntity> activeReceivables,
        Set<Long> receivableIdsToVoid,
        List<ReceivableAdjustment> adjustments
    ) {
        List<ReceivableItemEntity> activeRentReceivables = activeReceivables.stream()
            .filter(item -> ITEM_TYPE_RENT.equals(item.getItemType()))
            .sorted(Comparator
                .comparing(ReceivableItemEntity::getPeriodStartDate)
                .thenComparing(ReceivableItemEntity::getPeriodEndDate)
                .thenComparing(ReceivableItemEntity::getId))
            .toList();

        BigDecimal outstanding = BigDecimal.ZERO;
        LocalDate lastEffectiveEndDate = null;
        for (ReceivableItemEntity receivable : activeRentReceivables) {
            if (receivable.getPeriodStartDate().isAfter(checkoutDate)) {
                validateFutureReceivableCanBeCancelled(receivable, "租金");
                receivableIdsToVoid.add(receivable.getId());
                continue;
            }

            LocalDate effectiveEndDate = receivable.getPeriodEndDate().isAfter(checkoutDate)
                ? checkoutDate
                : receivable.getPeriodEndDate();
            if (lastEffectiveEndDate != null && !receivable.getPeriodStartDate().isAfter(lastEffectiveEndDate)) {
                throw new BusinessException("存在重叠的有效租金账单，请先整理后再退租结算");
            }

            BigDecimal currentAmountDue = normalizeAmount(receivable.getAmountDue());
            BigDecimal amountPaid = normalizeAmount(receivable.getAmountPaid());
            BigDecimal effectiveAmountDue = receivable.getPeriodEndDate().isAfter(checkoutDate)
                ? calculateRentAmount(lease, receivable.getPeriodStartDate(), checkoutDate)
                : currentAmountDue;
            if (amountPaid.compareTo(effectiveAmountDue) > 0) {
                throw new BusinessException("退租后租金账单已收金额超过应收金额，请先处理退款或调账");
            }

            if (receivable.getPeriodEndDate().isAfter(checkoutDate)
                || currentAmountDue.compareTo(effectiveAmountDue) != 0
                || isDueDateAfterCheckout(receivable.getDueDate(), checkoutDate)) {
                adjustments.add(new ReceivableAdjustment(
                    receivable.getId(),
                    effectiveEndDate,
                    resolveAdjustedDueDate(receivable.getDueDate(), checkoutDate),
                    effectiveAmountDue,
                    calculateReceivableStatus(effectiveAmountDue, amountPaid),
                    appendRemark(receivable.getRemark(), CHECKOUT_ADJUST_REMARK)
                ));
            }

            outstanding = outstanding.add(effectiveAmountDue.subtract(amountPaid));
            lastEffectiveEndDate = effectiveEndDate;
        }

        LocalDate latestCoveredDate = activeRentReceivables.stream()
            .filter(item -> !item.getPeriodStartDate().isAfter(checkoutDate))
            .map(item -> item.getPeriodEndDate().isAfter(checkoutDate) ? checkoutDate : item.getPeriodEndDate())
            .max(LocalDate::compareTo)
            .orElse(lease.getLeaseStartDate().minusDays(1));

        if (latestCoveredDate.isBefore(checkoutDate)) {
            LocalDate missingStartDate = latestCoveredDate.isBefore(lease.getLeaseStartDate())
                ? lease.getLeaseStartDate()
                : latestCoveredDate.plusDays(1);
            if (!missingStartDate.isAfter(checkoutDate)) {
                outstanding = outstanding.add(calculateRentAmount(lease, missingStartDate, checkoutDate));
            }
        }

        return outstanding.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveUtilitySettlementAmount(
        LeaseEntity lease,
        LocalDate checkoutDate,
        String itemType,
        List<ReceivableItemEntity> activeReceivables,
        Set<Long> receivableIdsToVoid
    ) {
        List<ReceivableItemEntity> activeUtilityReceivables = activeReceivables.stream()
            .filter(item -> itemType.equals(item.getItemType()))
            .sorted(Comparator
                .comparing(ReceivableItemEntity::getPeriodStartDate)
                .thenComparing(ReceivableItemEntity::getId))
            .toList();

        BigDecimal outstanding = BigDecimal.ZERO;
        Set<String> activeReceivableKeys = new LinkedHashSet<>();
        for (ReceivableItemEntity receivable : activeUtilityReceivables) {
            LocalDate chargeDate = receivable.getPeriodEndDate();
            if (chargeDate != null && chargeDate.isAfter(checkoutDate)) {
                validateFutureReceivableCanBeCancelled(receivable, utilityTypeLabel(itemType));
                receivableIdsToVoid.add(receivable.getId());
                continue;
            }

            String receivableKey = buildUtilityReceivableKey(receivable);
            if (!activeReceivableKeys.add(receivableKey)) {
                throw new BusinessException("存在重复的" + utilityTypeLabel(itemType) + "账单，请先整理后再退租结算");
            }

            BigDecimal amountDue = normalizeAmount(receivable.getAmountDue());
            BigDecimal amountPaid = normalizeAmount(receivable.getAmountPaid());
            if (amountPaid.compareTo(amountDue) > 0) {
                throw new BusinessException(utilityTypeLabel(itemType) + "账单已收金额超过应收金额，请先处理退款或调账");
            }
            outstanding = outstanding.add(amountDue.subtract(amountPaid));
        }

        Set<Long> billedReadingIds = activeUtilityReceivables.stream()
            .map(ReceivableItemEntity::getSourceId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Set<String> billedReadingDates = activeUtilityReceivables.stream()
            .map(item -> buildUtilityDateKey(itemType, item.getPeriodStartDate(), item.getPeriodEndDate()))
            .collect(Collectors.toSet());

        List<MeterReadingEntity> readings = meterReadingMapper.selectList(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getLeaseId, lease.getId())
            .eq(MeterReadingEntity::getType, itemType)
            .le(MeterReadingEntity::getReadingDate, checkoutDate)
            .orderByAsc(MeterReadingEntity::getReadingDate)
            .orderByAsc(MeterReadingEntity::getId));

        for (MeterReadingEntity reading : readings) {
            if (billedReadingIds.contains(reading.getId())) {
                continue;
            }
            String readingDateKey = buildUtilityDateKey(itemType, reading.getReadingDate(), reading.getReadingDate());
            if (billedReadingDates.contains(readingDateKey)) {
                continue;
            }
            outstanding = outstanding.add(normalizeAmount(reading.getTotalAmount()));
        }

        return outstanding.setScale(2, RoundingMode.HALF_UP);
    }

    private void applyCheckoutPlan(CheckoutPlan plan) {
        LocalDateTime now = LocalDateTime.now();

        for (Long receivableId : plan.receivableIdsToVoid()) {
            ReceivableItemEntity entity = receivableItemMapper.selectById(receivableId);
            if (entity == null || entity.getIsVoid() == 1) {
                continue;
            }
            entity.setIsVoid(1);
            entity.setVoidedAt(now);
            entity.setVoidReason(CHECKOUT_VOID_REASON);
            receivableItemMapper.updateById(entity);
        }

        for (ReceivableAdjustment adjustment : plan.adjustments()) {
            ReceivableItemEntity entity = receivableItemMapper.selectById(adjustment.receivableId());
            if (entity == null || entity.getIsVoid() == 1) {
                continue;
            }
            entity.setPeriodEndDate(adjustment.newPeriodEndDate());
            entity.setDueDate(adjustment.newDueDate());
            entity.setAmountDue(adjustment.newAmountDue());
            entity.setStatus(adjustment.newStatus());
            entity.setRemark(adjustment.newRemark());
            receivableItemMapper.updateById(entity);
        }
    }

    private BigDecimal normalizeDepositDeductAmount(LeaseEntity lease, BigDecimal depositDeductAmount) {
        BigDecimal normalizedAmount = depositDeductAmount == null ? BigDecimal.ZERO : depositDeductAmount;
        BigDecimal depositAmount = lease.getDepositAmount() == null ? BigDecimal.ZERO : lease.getDepositAmount();
        if (normalizedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("押金扣减不能小于 0");
        }
        if (normalizedAmount.compareTo(depositAmount) > 0) {
            throw new BusinessException("押金扣减不能大于押金金额");
        }
        return normalizedAmount;
    }

    private void validateCheckoutDate(LeaseEntity lease, LocalDate checkoutDate) {
        if (checkoutDate.isBefore(lease.getLeaseStartDate())) {
            throw new BusinessException("退租日期不能早于起租日期");
        }
        if (checkoutDate.isAfter(lease.getLeaseEndDate())) {
            throw new BusinessException("退租日期不能晚于租约到期日期");
        }
    }

    private void validateMutableLeaseStatus(LeaseUpsertRequest request) {
        if (!CURRENT_PAGE_STATUSES.contains(request.getStatus())) {
            throw new BusinessException("普通创建或编辑仅支持待生效和生效中的租约");
        }
        if (request.getCheckoutDate() != null) {
            throw new BusinessException("当前租约不允许直接写入退租日期，请走退租结算流程");
        }
    }

    private BigDecimal calculateRentAmount(LeaseEntity lease, LocalDate startDate, LocalDate endDate) {
        BigDecimal agreedRentAmount = lease.getAgreedRentAmount();
        if (agreedRentAmount == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return RentAmountCalculator.calculate(
            agreedRentAmount,
            lease.getAgreedRentMode(),
            startDate,
            endDate
        );
    }

    private void validateFutureReceivableCanBeCancelled(ReceivableItemEntity receivable, String itemLabel) {
        if (hasPayments(receivable.getId()) || normalizeAmount(receivable.getAmountPaid()).compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("退租后的" + itemLabel + "账单已存在收款记录，请先处理退款或调账");
        }
    }

    private boolean hasPayments(Long receivableId) {
        Long count = paymentRecordMapper.selectCount(new LambdaQueryWrapper<PaymentRecordEntity>()
            .eq(PaymentRecordEntity::getReceivableItemId, receivableId));
        return count != null && count > 0;
    }

    private String calculateReceivableStatus(BigDecimal amountDue, BigDecimal amountPaid) {
        if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
            return "UNPAID";
        }
        if (amountPaid.compareTo(amountDue) >= 0) {
            return "PAID";
        }
        return "PARTIAL";
    }

    private LocalDate resolveAdjustedDueDate(LocalDate currentDueDate, LocalDate checkoutDate) {
        if (currentDueDate == null || currentDueDate.isAfter(checkoutDate)) {
            return checkoutDate;
        }
        return currentDueDate;
    }

    private boolean isDueDateAfterCheckout(LocalDate dueDate, LocalDate checkoutDate) {
        return dueDate != null && dueDate.isAfter(checkoutDate);
    }

    private BigDecimal normalizeAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String appendRemark(String remark, String suffix) {
        if (!StringUtils.hasText(suffix)) {
            return remark;
        }
        if (!StringUtils.hasText(remark)) {
            return suffix;
        }
        if (remark.contains(suffix)) {
            return remark;
        }
        return remark + "；" + suffix;
    }

    private String buildUtilityReceivableKey(ReceivableItemEntity receivable) {
        if (receivable.getSourceId() != null) {
            return receivable.getItemType() + "#" + receivable.getSourceId();
        }
        return buildUtilityDateKey(receivable.getItemType(), receivable.getPeriodStartDate(), receivable.getPeriodEndDate());
    }

    private String buildUtilityDateKey(String itemType, LocalDate startDate, LocalDate endDate) {
        return itemType + "#" + startDate + "#" + endDate;
    }

    private String utilityTypeLabel(String itemType) {
        if (ITEM_TYPE_WATER.equals(itemType)) {
            return "水费";
        }
        if (ITEM_TYPE_ELECTRIC.equals(itemType)) {
            return "电费";
        }
        return itemType;
    }

    private LeaseCheckoutPreviewResponse toCheckoutPreviewResponse(
        Long settlementId,
        Long leaseId,
        LocalDate checkoutDate,
        Integer actualStayDays,
        BigDecimal rentAmount,
        BigDecimal waterAmount,
        BigDecimal electricAmount,
        BigDecimal depositAmount,
        BigDecimal depositDeductAmount,
        BigDecimal finalAmount,
        String remark,
        boolean confirmed
    ) {
        return new LeaseCheckoutPreviewResponse(
            settlementId,
            leaseId,
            toDateString(checkoutDate),
            actualStayDays,
            toDecimalString(rentAmount),
            toDecimalString(waterAmount),
            toDecimalString(electricAmount),
            toDecimalString(depositAmount),
            toDecimalString(depositDeductAmount),
            toDecimalString(finalAmount),
            remark == null ? "" : remark,
            confirmed
        );
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private String toDateString(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private String toDecimalString(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private record CheckoutPlan(
        Integer actualStayDays,
        BigDecimal rentAmount,
        BigDecimal waterAmount,
        BigDecimal electricAmount,
        BigDecimal finalAmount,
        List<Long> receivableIdsToVoid,
        List<ReceivableAdjustment> adjustments
    ) {
    }

    private record ReceivableAdjustment(
        Long receivableId,
        LocalDate newPeriodEndDate,
        LocalDate newDueDate,
        BigDecimal newAmountDue,
        String newStatus,
        String newRemark
    ) {
    }
}
