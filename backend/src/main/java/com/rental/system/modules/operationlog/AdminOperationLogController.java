package com.rental.system.modules.operationlog;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.operationlog.dto.OperationLogItemResponse;
import com.rental.system.modules.operationlog.dto.OperationLogPageQuery;
import com.rental.system.modules.operationlog.service.OperationLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/operation-logs")
public class AdminOperationLogController {

    private final OperationLogService operationLogService;

    public AdminOperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public ApiResponse<PageResponse<OperationLogItemResponse>> page(OperationLogPageQuery query) {
        return ApiResponse.success(operationLogService.page(query));
    }
}
