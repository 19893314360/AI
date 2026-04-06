package com.rental.system.modules.utility;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.utility.dto.MeterReadingItemResponse;
import com.rental.system.modules.utility.dto.MeterReadingPageQuery;
import com.rental.system.modules.utility.dto.MeterReadingUpsertRequest;
import com.rental.system.modules.utility.dto.UtilityPriceCreateRequest;
import com.rental.system.modules.utility.dto.UtilityPriceResponse;
import com.rental.system.modules.utility.service.UtilityService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminUtilityController {

    private final UtilityService utilityService;

    public AdminUtilityController(UtilityService utilityService) {
        this.utilityService = utilityService;
    }

    @GetMapping("/utility-prices")
    public ApiResponse<List<UtilityPriceResponse>> listPrices(@RequestParam(required = false) String type) {
        return ApiResponse.success(utilityService.listPrices(type));
    }

    @PostMapping("/utility-prices")
    public ApiResponse<UtilityPriceResponse> savePrice(@Valid @RequestBody UtilityPriceCreateRequest request) {
        return ApiResponse.success(utilityService.createPrice(request));
    }

    @GetMapping("/meter-readings")
    public ApiResponse<PageResponse<MeterReadingItemResponse>> pageMeterReadings(MeterReadingPageQuery query) {
        return ApiResponse.success(utilityService.pageAdmin(query));
    }

    @GetMapping("/meter-readings/{readingId}")
    public ApiResponse<MeterReadingItemResponse> detailMeterReading(@PathVariable Long readingId) {
        return ApiResponse.success(utilityService.detail(readingId));
    }

    @PostMapping("/meter-readings")
    public ApiResponse<MeterReadingItemResponse> createMeterReading(
        @Valid @RequestBody MeterReadingUpsertRequest request
    ) {
        return ApiResponse.success(utilityService.createMeterReading(request));
    }

    @PutMapping("/meter-readings/{readingId}")
    public ApiResponse<MeterReadingItemResponse> updateMeterReading(
        @PathVariable Long readingId,
        @Valid @RequestBody MeterReadingUpsertRequest request
    ) {
        return ApiResponse.success(utilityService.updateMeterReading(readingId, request));
    }

    @DeleteMapping("/meter-readings/{readingId}")
    public ApiResponse<Void> deleteMeterReading(@PathVariable Long readingId) {
        utilityService.deleteMeterReading(readingId);
        return ApiResponse.success(null);
    }
}
