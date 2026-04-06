package com.rental.system.modules.receivable.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.payment.mapper.PaymentRecordMapper;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.dto.ReceivableUpsertRequest;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReceivableServiceTest {

    @Mock
    private ReceivableItemMapper receivableItemMapper;
    @Mock
    private LeaseMapper leaseMapper;
    @Mock
    private TenantMapper tenantMapper;
    @Mock
    private RoomMapper roomMapper;
    @Mock
    private PropertyMapper propertyMapper;
    @Mock
    private PaymentRecordMapper paymentRecordMapper;
    @Mock
    private MeterReadingMapper meterReadingMapper;
    @Mock
    private ManagementScopeService managementScopeService;
    @Mock
    private OperationLogService operationLogService;

    private ReceivableService receivableService;

    @BeforeEach
    void setUp() {
        receivableService = new ReceivableService(
            receivableItemMapper,
            leaseMapper,
            tenantMapper,
            roomMapper,
            propertyMapper,
            paymentRecordMapper,
            meterReadingMapper,
            managementScopeService,
            operationLogService
        );
    }

    @Test
    void createShouldRejectOverlappingReceivablePeriod() {
        LeaseEntity lease = new LeaseEntity();
        lease.setId(1L);
        lease.setTenantId(2001L);
        lease.setRoomId(101L);
        lease.setLeaseStartDate(LocalDate.of(2026, 4, 1));
        lease.setLeaseEndDate(LocalDate.of(2026, 4, 30));
        when(leaseMapper.selectById(1L)).thenReturn(lease);
        when(managementScopeService.getAccessibleRoom(101L)).thenReturn(new RoomEntity());
        when(receivableItemMapper.selectOne(any()))
            .thenReturn(null)
            .thenReturn(new ReceivableItemEntity());

        ReceivableUpsertRequest request = new ReceivableUpsertRequest();
        request.setLeaseId(1L);
        request.setTenantId(2001L);
        request.setRoomId(101L);
        request.setItemType("RENT");
        request.setPeriodStartDate(LocalDate.of(2026, 4, 1));
        request.setPeriodEndDate(LocalDate.of(2026, 4, 30));
        request.setDueDate(LocalDate.of(2026, 4, 5));
        request.setAmountDue(new BigDecimal("2800.00"));

        BusinessException exception = assertThrows(BusinessException.class, () -> receivableService.create(request));

        assertThat(exception.getMessage()).isEqualTo("同一租约、费用类型下不允许存在重叠周期的应收项");
    }
}
