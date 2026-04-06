package com.rental.system.modules.operationlog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rental.system.modules.operationlog.entity.OperationLogEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLogEntity> {
}
