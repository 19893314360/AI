package com.rental.system.modules.receivable.dto;

import java.time.LocalDate;
import lombok.Data;
import org.springframework.util.StringUtils;

@Data
public class ReceivablePageQuery {

    private Long tenantId;

    private Long roomId;

    private Long leaseId;

    private String itemType;

    private String status;

    private String isOverdue;

    private LocalDate startDate;

    private LocalDate endDate;

    private Boolean includeHistory;

    private long pageNum = 1;

    private long pageSize = 10;

    public Boolean resolveIsOverdue() {
        if (!StringUtils.hasText(isOverdue)) {
            return null;
        }
        return Boolean.parseBoolean(isOverdue);
    }
}
