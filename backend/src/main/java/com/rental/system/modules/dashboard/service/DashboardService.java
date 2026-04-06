package com.rental.system.modules.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.dashboard.dto.DashboardOverviewResponse;
import com.rental.system.modules.lease.dto.LeaseItemResponse;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.lease.service.LeaseService;
import com.rental.system.modules.receivable.dto.ReceivableItemResponse;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.receivable.service.ReceivableService;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private static final int DEFAULT_EXPIRING_DAYS = 30;
    private static final int DEFAULT_REMINDER_LIMIT = 10;

    private final RoomMapper roomMapper;
    private final LeaseMapper leaseMapper;
    private final ReceivableItemMapper receivableItemMapper;
    private final ReceivableService receivableService;
    private final LeaseService leaseService;
    private final ManagementScopeService managementScopeService;

    public DashboardService(
        RoomMapper roomMapper,
        LeaseMapper leaseMapper,
        ReceivableItemMapper receivableItemMapper,
        ReceivableService receivableService,
        LeaseService leaseService,
        ManagementScopeService managementScopeService
    ) {
        this.roomMapper = roomMapper;
        this.leaseMapper = leaseMapper;
        this.receivableItemMapper = receivableItemMapper;
        this.receivableService = receivableService;
        this.leaseService = leaseService;
        this.managementScopeService = managementScopeService;
    }

    public DashboardOverviewResponse overview() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;

        long roomTotalCount = countRooms(null);
        long vacantRoomCount = countRooms("VACANT");
        long reservedRoomCount = countRooms("RESERVED");
        long occupiedRoomCount = countRooms("OCCUPIED");
        long overdueReceivableCount = countOverdueReceivables(today);
        long expiringLeaseCount = countExpiringLeases(today, DEFAULT_EXPIRING_DAYS);

        List<ReceivableItemEntity> currentMonthReceivables = receivableItemMapper.selectList(new LambdaQueryWrapper<ReceivableItemEntity>()
            .in(scopedRoomIds != null, ReceivableItemEntity::getRoomId, scopedRoomIds)
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .ge(ReceivableItemEntity::getDueDate, monthStart)
            .le(ReceivableItemEntity::getDueDate, monthEnd));

        BigDecimal currentMonthAmountDue = sum(currentMonthReceivables, true);
        BigDecimal currentMonthAmountPaid = sum(currentMonthReceivables, false);
        BigDecimal currentMonthAmountUnpaid = currentMonthAmountDue.subtract(currentMonthAmountPaid).max(BigDecimal.ZERO);

        return new DashboardOverviewResponse(
            roomTotalCount,
            vacantRoomCount,
            reservedRoomCount,
            occupiedRoomCount,
            formatDecimal(currentMonthAmountDue),
            formatDecimal(currentMonthAmountPaid),
            formatDecimal(currentMonthAmountUnpaid),
            overdueReceivableCount,
            expiringLeaseCount
        );
    }

    public List<ReceivableItemResponse> overdueReceivables() {
        return receivableService.listOverdue(DEFAULT_REMINDER_LIMIT);
    }

    public List<LeaseItemResponse> expiringLeases(Integer days) {
        int normalizedDays = days == null || days <= 0 ? DEFAULT_EXPIRING_DAYS : days;
        return leaseService.listExpiring(normalizedDays, DEFAULT_REMINDER_LIMIT);
    }

    private long countRooms(String status) {
        Long propertyId = managementScopeService.isLandlord() ? managementScopeService.findCurrentLandlordPropertyId() : null;
        if (managementScopeService.isLandlord() && propertyId == null) {
            return 0L;
        }

        Long count = roomMapper.selectCount(new LambdaQueryWrapper<RoomEntity>()
            .eq(propertyId != null, RoomEntity::getPropertyId, propertyId)
            .eq(status != null, RoomEntity::getStatus, status));
        return count == null ? 0L : count;
    }

    private long countOverdueReceivables(LocalDate today) {
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        Long count = receivableItemMapper.selectCount(new LambdaQueryWrapper<ReceivableItemEntity>()
            .in(scopedRoomIds != null, ReceivableItemEntity::getRoomId, scopedRoomIds)
            .eq(ReceivableItemEntity::getIsVoid, 0)
            .lt(ReceivableItemEntity::getDueDate, today)
            .ne(ReceivableItemEntity::getStatus, "PAID"));
        return count == null ? 0L : count;
    }

    private long countExpiringLeases(LocalDate today, int days) {
        List<Long> scopedRoomIds = managementScopeService.isLandlord() ? managementScopeService.listScopedRoomIds() : null;
        Long count = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .in(scopedRoomIds != null, LeaseEntity::getRoomId, scopedRoomIds)
            .in(LeaseEntity::getStatus, List.of("ACTIVE", "PENDING"))
            .ge(LeaseEntity::getLeaseEndDate, today)
            .le(LeaseEntity::getLeaseEndDate, today.plusDays(days)));
        return count == null ? 0L : count;
    }

    private BigDecimal sum(List<ReceivableItemEntity> items, boolean useAmountDue) {
        return items.stream()
            .map(item -> useAmountDue ? item.getAmountDue() : item.getAmountPaid())
            .filter(value -> value != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String formatDecimal(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}
