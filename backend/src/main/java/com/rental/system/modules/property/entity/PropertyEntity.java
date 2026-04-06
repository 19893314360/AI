package com.rental.system.modules.property.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("property")
public class PropertyEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ownerUserId;

    private String name;

    private String address;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
