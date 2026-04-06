package com.rental.system.modules.room;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.common.api.PageResponse;
import com.rental.system.modules.room.dto.PublicRoomDetailResponse;
import com.rental.system.modules.room.dto.PublicRoomItemResponse;
import com.rental.system.modules.room.dto.RoomPageQuery;
import com.rental.system.modules.room.service.RoomService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/rooms")
public class PublicRoomController {

    private final RoomService roomService;

    public PublicRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PublicRoomItemResponse>> list(RoomPageQuery query) {
        return ApiResponse.success(roomService.listPublic(query));
    }

    @GetMapping("/{roomId}")
    public ApiResponse<PublicRoomDetailResponse> detail(@PathVariable Long roomId) {
        return ApiResponse.success(roomService.detailPublic(roomId));
    }
}
