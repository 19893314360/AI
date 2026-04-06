package com.rental.system.modules.room.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("room_image")
public class RoomImageEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private String fileUrl;

    private Integer sortNo;

    private Integer isCover;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
