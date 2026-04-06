package com.rental.system.modules.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.system.modules.property.entity.PropertyEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PropertyMapper extends BaseMapper<PropertyEntity> {
}

