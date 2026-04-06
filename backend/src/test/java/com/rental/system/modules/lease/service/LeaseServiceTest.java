package com.rental.system.modules.lease.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.auth.mapper.UserMapper;
import com.rental.system.modules.lease.dto.LeaseUpsertRequest;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseCheckoutSettlementMapper;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.payment.mapper.PaymentRecordMapper;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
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
class LeaseServiceTest {

    @Mock
    private LeaseMapper leaseMapper;
    @Mock
    private LeaseCheckoutSettlementMapper leaseCheckoutSettlementMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private RoomMapper roomMapper;
    @Mock
    private TenantMapper tenantMapper;
    @Mock
    private PropertyMapper propertyMapper;
    @Mock
    private MeterReadingMapper meterReadingMapper;
    @Mock
    private ReceivableItemMapper receivableItemMapper;
    @Mock
    private PaymentRecordMapper paymentRecordMapper;
    @Mock
    private ManagementScopeService managementScopeService;
    @Mock
    private OperationLogService operationLogService;

    private LeaseService leaseService;

    @BeforeEach
    void setUp() {
        leaseService = new LeaseService(
            leaseMapper,
            leaseCheckoutSettlementMapper,
            userMapper,
            roomMapper,
            tenantMapper,
            propertyMapper,
            meterReadingMapper,
            receivableItemMapper,
            paymentRecordMapper,
            managementScopeService,
            operationLogService
        );
    }

    @Test
    void createShouldRejectHistoryStatusInMutableFlow() {
        LeaseUpsertRequest request = buildRequest();
        request.setStatus("ENDED");
        request.setCheckoutDate(LocalDate.of(2026, 4, 30));

        BusinessException exception = assertThrows(BusinessException.class, () -> leaseService.create(request));

        assertThat(exception.getMessage()).isEqualTo("普通创建或编辑仅支持待生效和生效中的租约");
    }

    @Test
    void updateShouldRejectChangingRoomDirectly() {
        LeaseEntity existing = new LeaseEntity();
        existing.setId(1L);
        existing.setRoomId(101L);
        existing.setTenantId(201L);
        existing.setStatus("ACTIVE");
        when(managementScopeService.getAccessibleLease(1L)).thenReturn(existing);

        LeaseUpsertRequest request = buildRequest();
        request.setRoomId(102L);
        request.setTenantId(201L);

        BusinessException exception = assertThrows(BusinessException.class, () -> leaseService.update(1L, request));

        assertThat(exception.getMessage()).isEqualTo("租约编辑不允许直接更换房间");
    }

    private LeaseUpsertRequest buildRequest() {
        LeaseUpsertRequest request = new LeaseUpsertRequest();
        request.setRoomId(101L);
        request.setTenantId(201L);
        request.setLeaseStartDate(LocalDate.of(2026, 4, 1));
        request.setLeaseEndDate(LocalDate.of(2026, 4, 30));
        request.setAgreedRentMode("MONTH");
        request.setAgreedRentAmount(new BigDecimal("2800.00"));
        request.setDepositAmount(new BigDecimal("1000.00"));
        request.setRentDueDay(5);
        request.setStatus("ACTIVE");
        request.setRemark("test");
        return request;
    }
}
