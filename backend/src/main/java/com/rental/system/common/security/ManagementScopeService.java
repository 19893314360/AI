package com.rental.system.common.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class ManagementScopeService {

    private final PropertyMapper propertyMapper;
    private final RoomMapper roomMapper;
    private final LeaseMapper leaseMapper;
    private final ReceivableItemMapper receivableItemMapper;

    public ManagementScopeService(
        PropertyMapper propertyMapper,
        RoomMapper roomMapper,
        LeaseMapper leaseMapper,
        ReceivableItemMapper receivableItemMapper
    ) {
        this.propertyMapper = propertyMapper;
        this.roomMapper = roomMapper;
        this.leaseMapper = leaseMapper;
        this.receivableItemMapper = receivableItemMapper;
    }

    public boolean isAdmin() {
        return SecurityUtils.isCurrentUserAdmin();
    }

    public boolean isLandlord() {
        return SecurityUtils.isCurrentUserLandlord();
    }

    public Long getCurrentUserId() {
        return SecurityUtils.getCurrentUser().id();
    }

    public Long findCurrentLandlordPropertyId() {
        if (!isLandlord()) {
            return null;
        }

        PropertyEntity property = propertyMapper.selectOne(new LambdaQueryWrapper<PropertyEntity>()
            .eq(PropertyEntity::getOwnerUserId, getCurrentUserId())
            .last("limit 1"));
        return property == null ? null : property.getId();
    }

    public Long getCurrentLandlordPropertyId() {
        Long propertyId = findCurrentLandlordPropertyId();
        if (propertyId == null) {
            throw new BusinessException(403, "当前房东账号未初始化房屋信息");
        }
        return propertyId;
    }

    public List<Long> listScopedRoomIds() {
        if (!isLandlord()) {
            return List.of();
        }

        Long propertyId = findCurrentLandlordPropertyId();
        if (propertyId == null) {
            return List.of();
        }

        return roomMapper.selectList(new LambdaQueryWrapper<RoomEntity>()
                .eq(RoomEntity::getPropertyId, propertyId))
            .stream()
            .map(RoomEntity::getId)
            .toList();
    }

    public PropertyEntity getAccessibleProperty(Long propertyId) {
        PropertyEntity property = propertyMapper.selectById(propertyId);
        if (property == null) {
            throw new BusinessException("房屋信息不存在");
        }
        if (isLandlord() && !Objects.equals(property.getOwnerUserId(), getCurrentUserId())) {
            throw new BusinessException(403, "无权访问该房屋信息");
        }
        return property;
    }

    public RoomEntity getAccessibleRoom(Long roomId) {
        RoomEntity room = roomMapper.selectById(roomId);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }
        getAccessibleProperty(room.getPropertyId());
        return room;
    }

    public LeaseEntity getAccessibleLease(Long leaseId) {
        LeaseEntity lease = leaseMapper.selectById(leaseId);
        if (lease == null) {
            throw new BusinessException("租约不存在");
        }
        getAccessibleRoom(lease.getRoomId());
        return lease;
    }

    public ReceivableItemEntity getAccessibleReceivable(Long receivableId) {
        ReceivableItemEntity entity = receivableItemMapper.selectById(receivableId);
        if (entity == null) {
            throw new BusinessException("应收项不存在");
        }
        getAccessibleRoom(entity.getRoomId());
        return entity;
    }
}
