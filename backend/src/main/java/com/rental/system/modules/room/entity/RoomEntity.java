package com.rental.system.modules.room.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("room")
public class RoomEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long propertyId;

    private String roomNo;

    private Integer floorNo;

    private BigDecimal area;

    private String roomType;

    private String status;

    private String auditStatus;

    private String auditRemark;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    private String coverImageUrl;

    private String contactPhone;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
