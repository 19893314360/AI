package com.rental.system.modules.operationlog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("operation_log")
public class OperationLogEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long operatorUserId;

    private String bizType;

    private Long bizId;

    private String action;

    private String beforeJson;

    private String afterJson;

    private LocalDateTime createdAt;
}
