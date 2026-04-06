package com.rental.system.modules.lease.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("lease_checkout_settlement")
public class LeaseCheckoutSettlementEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long leaseId;

    private LocalDate checkoutDate;

    private Integer actualStayDays;

    private BigDecimal rentAmount;

    private BigDecimal waterAmount;

    private BigDecimal electricAmount;

    private BigDecimal depositAmount;

    private BigDecimal depositDeductAmount;

    private BigDecimal finalAmount;

    private String remark;

    private LocalDateTime createdAt;
}
