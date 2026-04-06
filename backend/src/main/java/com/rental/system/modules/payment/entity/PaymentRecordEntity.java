package com.rental.system.modules.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("payment_record")
public class PaymentRecordEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long receivableItemId;

    private LocalDateTime payDate;

    private BigDecimal payAmount;

    private String payMethod;

    private String remark;

    private String voucherUrl;

    private Long createdBy;

    private LocalDateTime createdAt;
}

