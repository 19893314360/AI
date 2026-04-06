package com.rental.system.modules.lease.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.system.modules.lease.entity.LeaseEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LeaseMapper extends BaseMapper<LeaseEntity> {
}

