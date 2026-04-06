package com.rental.system.modules.utility.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("meter_reading")
public class MeterReadingEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private Long leaseId;

    private String type;

    private LocalDate readingDate;

    private BigDecimal currentReading;

    private BigDecimal previousReading;

    private BigDecimal usageAmount;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    private LocalDateTime lastPaidAt;

    private String remark;

    private String photoUrl;

    private Long createdBy;

    private LocalDateTime createdAt;
}
