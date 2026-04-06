package com.rental.system.modules.receivable.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("receivable_item")
public class ReceivableItemEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long leaseId;

    private Long tenantId;

    private Long roomId;

    private String itemType;

    private LocalDate periodStartDate;

    private LocalDate periodEndDate;

    private LocalDate dueDate;

    private BigDecimal amountDue;

    private BigDecimal amountPaid;

    private String status;

    private Integer isVoid;

    private LocalDateTime voidedAt;

    private String voidReason;

    private String sourceType;

    private Long sourceId;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

