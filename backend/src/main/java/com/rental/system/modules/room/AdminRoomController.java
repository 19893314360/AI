package com.rental.system.modules.room;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.room.dto.AdminRoomItemResponse;
import com.rental.system.modules.room.dto.RoomAuditRequest;
import com.rental.system.modules.room.dto.RoomOfferPriceRequest;
import com.rental.system.modules.room.dto.RoomOfferPriceResponse;
import com.rental.system.modules.room.dto.RoomPageQuery;
import com.rental.system.modules.room.dto.RoomStatusUpdateRequest;
import com.rental.system.modules.room.dto.RoomUpsertRequest;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.service.RoomService;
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
@RequestMapping("/api/admin/rooms")
public class AdminRoomController {

    private final RoomService roomService;

    public AdminRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminRoomItemResponse>> list(RoomPageQuery query) {
        return ApiResponse.success(roomService.listAdmin(query));
    }

    @GetMapping("/{roomId}")
    public ApiResponse<RoomEntity> detail(@PathVariable Long roomId) {
        return ApiResponse.success(roomService.getById(roomId));
    }

    @PostMapping
    public ApiResponse<RoomEntity> create(@Valid @RequestBody RoomUpsertRequest request) {
        return ApiResponse.success(roomService.create(request));
    }

    @PutMapping("/{roomId}")
    public ApiResponse<RoomEntity> update(@PathVariable Long roomId, @Valid @RequestBody RoomUpsertRequest request) {
        return ApiResponse.success(roomService.update(roomId, request));
    }

    @PutMapping("/{roomId}/status")
    public ApiResponse<RoomEntity> updateStatus(
        @PathVariable Long roomId,
        @Valid @RequestBody RoomStatusUpdateRequest request
    ) {
        return ApiResponse.success(roomService.updateStatus(roomId, request));
    }

    @PutMapping("/{roomId}/audit")
    public ApiResponse<RoomEntity> audit(
        @PathVariable Long roomId,
        @Valid @RequestBody RoomAuditRequest request
    ) {
        return ApiResponse.success(roomService.audit(roomId, request));
    }

    @GetMapping("/{roomId}/offer-prices")
    public ApiResponse<List<RoomOfferPriceResponse>> listOfferPrices(@PathVariable Long roomId) {
        return ApiResponse.success(roomService.listOfferPrices(roomId));
    }

    @PostMapping("/{roomId}/offer-prices")
    public ApiResponse<RoomOfferPriceResponse> saveOfferPrice(
        @PathVariable Long roomId,
        @Valid @RequestBody RoomOfferPriceRequest request
    ) {
        return ApiResponse.success(roomService.saveOfferPrice(roomId, request));
    }

    @DeleteMapping("/{roomId}")
    public ApiResponse<Void> delete(@PathVariable Long roomId) {
        roomService.delete(roomId);
        return ApiResponse.success(null);
    }
}
