package com.rental.system.modules.room.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.file.service.LocalFileStorageService;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.dto.RoomStatusUpdateRequest;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomImageMapper;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.room.mapper.RoomOfferPriceMapper;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomMapper roomMapper;
    @Mock
    private PropertyMapper propertyMapper;
    @Mock
    private RoomImageMapper roomImageMapper;
    @Mock
    private RoomOfferPriceMapper roomOfferPriceMapper;
    @Mock
    private LeaseMapper leaseMapper;
    @Mock
    private MeterReadingMapper meterReadingMapper;
    @Mock
    private ReceivableItemMapper receivableItemMapper;
    @Mock
    private ManagementScopeService managementScopeService;
    @Mock
    private LocalFileStorageService localFileStorageService;

    private RoomService roomService;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(
            roomMapper,
            propertyMapper,
            roomImageMapper,
            roomOfferPriceMapper,
            leaseMapper,
            meterReadingMapper,
            receivableItemMapper,
            managementScopeService,
            localFileStorageService
        );
    }

    @Test
    void updateStatusShouldRejectVacantWhenActiveLeaseExists() {
        RoomEntity room = new RoomEntity();
        room.setId(1L);
        room.setStatus("OCCUPIED");
        when(managementScopeService.getAccessibleRoom(1L)).thenReturn(room);
        when(leaseMapper.selectCount(any())).thenReturn(1L);

        RoomStatusUpdateRequest request = new RoomStatusUpdateRequest();
        request.setStatus("VACANT");

        BusinessException exception = assertThrows(BusinessException.class, () -> roomService.updateStatus(1L, request));

        assertThat(exception.getMessage()).contains("OCCUPIED");
    }

    @Test
    void updateStatusShouldAllowVacantWhenNoLeases() {
        RoomEntity room = new RoomEntity();
        room.setId(2L);
        room.setStatus("RESERVED");
        when(managementScopeService.getAccessibleRoom(2L)).thenReturn(room);
        when(leaseMapper.selectCount(any())).thenReturn(0L, 0L, 0L);

        RoomStatusUpdateRequest request = new RoomStatusUpdateRequest();
        request.setStatus("VACANT");

        RoomEntity updated = roomService.updateStatus(2L, request);

        assertThat(updated.getStatus()).isEqualTo("VACANT");
        verify(roomMapper).updateById(room);
    }

    @Test
    void updateStatusShouldRejectWhenUnfinishedLegacyLeaseExists() {
        RoomEntity room = new RoomEntity();
        room.setId(3L);
        room.setStatus("RESERVED");
        when(managementScopeService.getAccessibleRoom(3L)).thenReturn(room);
        when(leaseMapper.selectCount(any())).thenReturn(0L, 0L, 1L);

        RoomStatusUpdateRequest request = new RoomStatusUpdateRequest();
        request.setStatus("VACANT");

        BusinessException exception = assertThrows(BusinessException.class, () -> roomService.updateStatus(3L, request));

        assertThat(exception.getMessage()).contains("未完结租约");
    }
}
