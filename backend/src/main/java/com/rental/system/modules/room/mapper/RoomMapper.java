package com.rental.system.modules.room.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.system.modules.room.entity.RoomEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RoomMapper extends BaseMapper<RoomEntity> {
}

