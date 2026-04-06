package com.rental.system.modules.room.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomStatusUpdateRequest {

    @NotBlank(message = "状态不能为空")
    private String status;
}

