package com.rental.system.modules.utility.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("utility_price")
public class UtilityPriceEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ownerUserId;

    private String type;

    private BigDecimal unitPrice;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
