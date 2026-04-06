package com.rental.system.modules.property;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.property.dto.PropertyUpsertRequest;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.service.PropertyService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/properties")
public class AdminPropertyController {

    private final PropertyService propertyService;

    public AdminPropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping
    public ApiResponse<List<PropertyEntity>> list() {
        return ApiResponse.success(propertyService.list());
    }

    @GetMapping("/{propertyId}")
    public ApiResponse<PropertyEntity> detail(@PathVariable Long propertyId) {
        return ApiResponse.success(propertyService.getById(propertyId));
    }

    @PostMapping
    public ApiResponse<PropertyEntity> create(@Valid @RequestBody PropertyUpsertRequest request) {
        return ApiResponse.success(propertyService.create(request));
    }

    @PutMapping("/{propertyId}")
    public ApiResponse<PropertyEntity> update(
        @PathVariable Long propertyId,
        @Valid @RequestBody PropertyUpsertRequest request
    ) {
        return ApiResponse.success(propertyService.update(propertyId, request));
    }

    @DeleteMapping("/{propertyId}")
    public ApiResponse<Void> delete(@PathVariable Long propertyId) {
        propertyService.delete(propertyId);
        return ApiResponse.success(null);
    }
}
