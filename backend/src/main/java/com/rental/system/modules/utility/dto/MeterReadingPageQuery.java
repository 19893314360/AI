package com.rental.system.modules.utility.dto;

import java.time.LocalDate;
import lombok.Data;

@Data
public class MeterReadingPageQuery {

    private Long roomId;

    private Long leaseId;

    private String type;

    private LocalDate startDate;

    private LocalDate endDate;

    private long pageNum = 1;

    private long pageSize = 10;
}
