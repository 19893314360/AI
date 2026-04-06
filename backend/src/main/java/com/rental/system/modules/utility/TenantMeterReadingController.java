package com.rental.system.modules.utility;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.utility.dto.MeterReadingItemResponse;
import com.rental.system.modules.utility.dto.MeterReadingPageQuery;
import com.rental.system.modules.utility.service.UtilityService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant/my/meter-readings")
public class TenantMeterReadingController {

    private final UtilityService utilityService;

    public TenantMeterReadingController(UtilityService utilityService) {
        this.utilityService = utilityService;
    }

    @GetMapping
    public ApiResponse<PageResponse<MeterReadingItemResponse>> page(MeterReadingPageQuery query) {
        return ApiResponse.success(utilityService.pageCurrentTenant(query));
    }

    @GetMapping("/{readingId}")
    public ApiResponse<MeterReadingItemResponse> detail(@PathVariable Long readingId) {
        return ApiResponse.success(utilityService.detailCurrentTenant(readingId));
    }
}
