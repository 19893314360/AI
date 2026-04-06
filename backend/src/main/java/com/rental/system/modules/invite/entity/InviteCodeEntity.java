package com.rental.system.modules.invite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("invite_code")
public class InviteCodeEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String role;

    private String status;

    private String remark;

    private Long createdBy;

    private Long usedBy;

    private LocalDateTime expiresAt;

    private LocalDateTime usedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
