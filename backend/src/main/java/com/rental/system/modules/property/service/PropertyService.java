package com.rental.system.modules.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.property.dto.PropertyUpsertRequest;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.mapper.RoomMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PropertyService {

    private final PropertyMapper propertyMapper;
    private final RoomMapper roomMapper;
    private final ManagementScopeService managementScopeService;

    public PropertyService(
        PropertyMapper propertyMapper,
        RoomMapper roomMapper,
        ManagementScopeService managementScopeService
    ) {
        this.propertyMapper = propertyMapper;
        this.roomMapper = roomMapper;
        this.managementScopeService = managementScopeService;
    }

    public List<PropertyEntity> list() {
        LambdaQueryWrapper<PropertyEntity> wrapper = new LambdaQueryWrapper<PropertyEntity>()
            .eq(managementScopeService.isLandlord(), PropertyEntity::getOwnerUserId, managementScopeService.getCurrentUserId())
            .orderByDesc(PropertyEntity::getId);
        return propertyMapper.selectList(wrapper);
    }

    public PropertyEntity getById(Long propertyId) {
        return managementScopeService.getAccessibleProperty(propertyId);
    }

    public PropertyEntity create(PropertyUpsertRequest request) {
        if (managementScopeService.isLandlord()) {
            PropertyEntity existing = propertyMapper.selectOne(new LambdaQueryWrapper<PropertyEntity>()
                .eq(PropertyEntity::getOwnerUserId, managementScopeService.getCurrentUserId())
                .last("limit 1"));
            if (existing != null) {
                throw new BusinessException("房东账号已存在房屋信息");
            }
        }

        PropertyEntity entity = new PropertyEntity();
        entity.setOwnerUserId(managementScopeService.isLandlord() ? managementScopeService.getCurrentUserId() : null);
        entity.setName(request.getName());
        entity.setAddress(request.getAddress());
        entity.setRemark(request.getRemark());
        propertyMapper.insert(entity);
        return entity;
    }

    public PropertyEntity update(Long propertyId, PropertyUpsertRequest request) {
        PropertyEntity entity = getById(propertyId);
        entity.setName(request.getName());
        entity.setAddress(request.getAddress());
        entity.setRemark(request.getRemark());
        propertyMapper.updateById(entity);
        return entity;
    }

    @Transactional
    public void delete(Long propertyId) {
        getById(propertyId);

        Long roomCount = roomMapper.selectCount(new LambdaQueryWrapper<RoomEntity>()
            .eq(RoomEntity::getPropertyId, propertyId));
        if (roomCount != null && roomCount > 0) {
            throw new BusinessException("该房源下仍有房间，不能删除");
        }

        propertyMapper.deleteById(propertyId);
    }
}
