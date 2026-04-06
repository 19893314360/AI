package com.rental.system.modules.lease.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("lease")
public class LeaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private Long tenantId;

    private LocalDate leaseStartDate;

    private LocalDate leaseEndDate;

    private String agreedRentMode;

    private BigDecimal agreedRentAmount;

    private BigDecimal depositAmount;

    private Integer rentDueDay;

    private String status;

    private LocalDate checkoutDate;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

