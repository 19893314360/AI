package com.rental.system.modules.utility.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MeterReadingUpsertRequest {

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotNull(message = "租约不能为空")
    private Long leaseId;

    @NotBlank(message = "费用类型不能为空")
    private String type;

    @NotNull(message = "抄表日期不能为空")
    private LocalDate readingDate;

    @NotNull(message = "当前刻度不能为空")
    private BigDecimal currentReading;

    @NotNull(message = "上次刻度不能为空")
    private BigDecimal previousReading;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastPaidAt;

    private String photoUrl;

    private String remark;
}
