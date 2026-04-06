package com.rental.system.modules.utility.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.LoginUser;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.tenant.mapper.TenantMapper;
import com.rental.system.modules.utility.dto.MeterReadingUpsertRequest;
import com.rental.system.modules.utility.entity.MeterReadingEntity;
import com.rental.system.modules.utility.entity.UtilityPriceEntity;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import com.rental.system.modules.utility.mapper.UtilityPriceMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class UtilityServiceTest {

    @Mock
    private UtilityPriceMapper utilityPriceMapper;
    @Mock
    private MeterReadingMapper meterReadingMapper;
    @Mock
    private LeaseMapper leaseMapper;
    @Mock
    private RoomMapper roomMapper;
    @Mock
    private TenantMapper tenantMapper;
    @Mock
    private PropertyMapper propertyMapper;
    @Mock
    private ReceivableItemMapper receivableItemMapper;
    @Mock
    private ManagementScopeService managementScopeService;
    @Mock
    private OperationLogService operationLogService;

    private UtilityService utilityService;

    @BeforeEach
    void setUp() {
        utilityService = new UtilityService(
            utilityPriceMapper,
            meterReadingMapper,
            leaseMapper,
            roomMapper,
            tenantMapper,
            propertyMapper,
            receivableItemMapper,
            managementScopeService,
            operationLogService
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createMeterReadingShouldRejectBrokenReadingContinuity() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(new LoginUser(9001L, "landlord", "LANDLORD"), null)
        );

        RoomEntity room = new RoomEntity();
        room.setId(101L);
        when(roomMapper.selectById(101L)).thenReturn(room);
        when(managementScopeService.getAccessibleRoom(101L)).thenReturn(room);
        when(managementScopeService.isLandlord()).thenReturn(true);

        LeaseEntity lease = new LeaseEntity();
        lease.setId(1L);
        lease.setRoomId(101L);
        lease.setTenantId(2001L);
        lease.setStatus("ACTIVE");
        lease.setLeaseStartDate(LocalDate.of(2026, 4, 1));
        lease.setLeaseEndDate(LocalDate.of(2026, 4, 30));
        when(leaseMapper.selectById(1L)).thenReturn(lease);

        UtilityPriceEntity price = new UtilityPriceEntity();
        price.setUnitPrice(new BigDecimal("3.50"));
        when(utilityPriceMapper.selectOne(any())).thenReturn(price);

        MeterReadingEntity previous = new MeterReadingEntity();
        previous.setCurrentReading(new BigDecimal("100.00"));
        when(meterReadingMapper.selectOne(any()))
            .thenReturn(null)
            .thenReturn(previous)
            .thenReturn(null);

        MeterReadingUpsertRequest request = new MeterReadingUpsertRequest();
        request.setRoomId(101L);
        request.setLeaseId(1L);
        request.setType("WATER");
        request.setReadingDate(LocalDate.of(2026, 4, 10));
        request.setCurrentReading(new BigDecimal("120.00"));
        request.setPreviousReading(new BigDecimal("90.00"));

        BusinessException exception = assertThrows(BusinessException.class, () -> utilityService.createMeterReading(request));

        assertThat(exception.getMessage()).isEqualTo("本次上次刻度必须等于上一条抄表的当前刻度");
    }
}
