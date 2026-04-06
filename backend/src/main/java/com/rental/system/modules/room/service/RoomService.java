package com.rental.system.modules.room.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.system.common.api.PageResponse;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.modules.file.service.LocalFileStorageService;
import com.rental.system.modules.lease.entity.LeaseEntity;
import com.rental.system.modules.lease.mapper.LeaseMapper;
import com.rental.system.modules.property.entity.PropertyEntity;
import com.rental.system.modules.property.mapper.PropertyMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.mapper.ReceivableItemMapper;
import com.rental.system.modules.room.dto.AdminRoomItemResponse;
import com.rental.system.modules.room.dto.PublicRoomDetailResponse;
import com.rental.system.modules.room.dto.PublicRoomOfferPriceResponse;
import com.rental.system.modules.room.dto.PublicRoomItemResponse;
import com.rental.system.modules.room.dto.RoomAuditRequest;
import com.rental.system.modules.room.dto.RoomOfferPriceRequest;
import com.rental.system.modules.room.dto.RoomOfferPriceResponse;
import com.rental.system.modules.room.dto.RoomPageQuery;
import com.rental.system.modules.room.dto.RoomStatusUpdateRequest;
import com.rental.system.modules.room.dto.RoomUpsertRequest;
import com.rental.system.modules.room.dto.YearOfferPriceResponse;
import com.rental.system.modules.room.entity.RoomEntity;
import com.rental.system.modules.room.entity.RoomImageEntity;
import com.rental.system.modules.room.entity.RoomOfferPriceEntity;
import com.rental.system.modules.room.mapper.RoomImageMapper;
import com.rental.system.modules.room.mapper.RoomMapper;
import com.rental.system.modules.room.mapper.RoomOfferPriceMapper;
import com.rental.system.modules.utility.entity.MeterReadingEntity;
import com.rental.system.modules.utility.mapper.MeterReadingMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RoomService {

    private static final List<String> SUPPORTED_RENT_MODES = List.of("YEAR", "MONTH", "DAY");
    private static final List<String> SUPPORTED_AUDIT_STATUSES = List.of("PENDING", "APPROVED", "REJECTED");
    private static final List<String> SUPPORTED_ROOM_STATUSES = List.of("VACANT", "RESERVED", "OCCUPIED");

    private final RoomMapper roomMapper;
    private final PropertyMapper propertyMapper;
    private final RoomImageMapper roomImageMapper;
    private final RoomOfferPriceMapper roomOfferPriceMapper;
    private final LeaseMapper leaseMapper;
    private final MeterReadingMapper meterReadingMapper;
    private final ReceivableItemMapper receivableItemMapper;
    private final ManagementScopeService managementScopeService;
    private final LocalFileStorageService localFileStorageService;

    public RoomService(
        RoomMapper roomMapper,
        PropertyMapper propertyMapper,
        RoomImageMapper roomImageMapper,
        RoomOfferPriceMapper roomOfferPriceMapper,
        LeaseMapper leaseMapper,
        MeterReadingMapper meterReadingMapper,
        ReceivableItemMapper receivableItemMapper,
        ManagementScopeService managementScopeService,
        LocalFileStorageService localFileStorageService
    ) {
        this.roomMapper = roomMapper;
        this.propertyMapper = propertyMapper;
        this.roomImageMapper = roomImageMapper;
        this.roomOfferPriceMapper = roomOfferPriceMapper;
        this.leaseMapper = leaseMapper;
        this.meterReadingMapper = meterReadingMapper;
        this.receivableItemMapper = receivableItemMapper;
        this.managementScopeService = managementScopeService;
        this.localFileStorageService = localFileStorageService;
    }

    public PageResponse<AdminRoomItemResponse> listAdmin(RoomPageQuery query) {
        Page<RoomEntity> page = buildRoomPage(query, false);
        List<AdminRoomItemResponse> list = mapAdminRooms(page.getRecords());
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), list);
    }

    public PageResponse<PublicRoomItemResponse> listPublic(RoomPageQuery query) {
        Page<RoomEntity> page = buildRoomPage(query, true);
        List<PublicRoomItemResponse> list = mapPublicRooms(page.getRecords());
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), list);
    }

    public PublicRoomDetailResponse detailPublic(Long roomId) {
        RoomEntity room = roomMapper.selectOne(new LambdaQueryWrapper<RoomEntity>()
            .eq(RoomEntity::getId, roomId)
            .eq(RoomEntity::getAuditStatus, "APPROVED")
            .last("limit 1"));
        if (room == null) {
            throw new BusinessException("房间不存在或暂未公开");
        }

        PropertyEntity property = propertyMapper.selectById(room.getPropertyId());
        List<RoomImageEntity> roomImages = roomImageMapper.selectList(new LambdaQueryWrapper<RoomImageEntity>()
            .eq(RoomImageEntity::getRoomId, roomId)
            .orderByAsc(RoomImageEntity::getSortNo)
            .orderByAsc(RoomImageEntity::getId));
        List<RoomOfferPriceEntity> offerPrices = roomOfferPriceMapper.selectList(new LambdaQueryWrapper<RoomOfferPriceEntity>()
            .eq(RoomOfferPriceEntity::getRoomId, roomId)
            .eq(RoomOfferPriceEntity::getStatus, "ENABLED")
            .orderByDesc(RoomOfferPriceEntity::getIsDefaultDisplay)
            .orderByAsc(RoomOfferPriceEntity::getId));

        return new PublicRoomDetailResponse(
            room.getId(),
            room.getPropertyId(),
            property == null ? "" : defaultString(property.getName()),
            property == null ? "" : defaultString(property.getAddress()),
            room.getRoomNo(),
            room.getFloorNo(),
            room.getRoomType(),
            formatDecimal(room.getArea()),
            room.getStatus(),
            resolveCoverImageUrl(room, roomImages),
            resolveCoverThumbnailUrl(room, roomImages),
            toImageUrls(roomImages),
            offerPrices.stream().map(this::toPublicOfferPriceResponse).toList(),
            defaultString(room.getContactPhone()),
            defaultString(room.getRemark())
        );
    }

    public RoomEntity getById(Long roomId) {
        return managementScopeService.getAccessibleRoom(roomId);
    }

    @Transactional
    public RoomEntity create(RoomUpsertRequest request) {
        Long propertyId = resolvePropertyId(request.getPropertyId());
        validatePropertyExists(propertyId);
        ensureRoomUnique(propertyId, request.getRoomNo(), null);
        RoomImagesSnapshot roomImages = normalizeRoomImages(request.getImageUrls(), request.getCoverImageUrl());

        RoomEntity room = new RoomEntity();
        fillRoom(room, request, propertyId, roomImages.coverImageUrl());
        applyInitialAudit(room);
        roomMapper.insert(room);
        replaceRoomImages(room.getId(), roomImages.imageUrls(), roomImages.coverImageUrl());
        return room;
    }

    @Transactional
    public RoomEntity update(Long roomId, RoomUpsertRequest request) {
        RoomEntity room = getById(roomId);
        String normalizedStatus = normalizeRoomStatus(request.getStatus());
        Long propertyId = resolvePropertyId(request.getPropertyId());
        validatePropertyExists(propertyId);
        ensureRoomUnique(propertyId, request.getRoomNo(), roomId);
        validateStatusAgainstLeases(roomId, normalizedStatus);
        RoomImagesSnapshot roomImages = normalizeRoomImages(request.getImageUrls(), request.getCoverImageUrl());
        fillRoom(room, request, propertyId, roomImages.coverImageUrl());
        if (managementScopeService.isLandlord()) {
            resetAuditToPending(room);
        }
        roomMapper.updateById(room);
        replaceRoomImages(room.getId(), roomImages.imageUrls(), roomImages.coverImageUrl());
        return room;
    }

    public RoomEntity updateStatus(Long roomId, RoomStatusUpdateRequest request) {
        RoomEntity room = getById(roomId);
        String normalizedStatus = normalizeRoomStatus(request.getStatus());
        validateStatusAgainstLeases(roomId, normalizedStatus);
        room.setStatus(normalizedStatus);
        roomMapper.updateById(room);
        return room;
    }

    public RoomEntity audit(Long roomId, RoomAuditRequest request) {
        if (!managementScopeService.isAdmin()) {
            throw new BusinessException(403, "当前账号无权审核房间");
        }

        RoomEntity room = getById(roomId);
        validateAuditStatus(request.getAuditStatus());
        String auditRemark = StringUtils.hasText(request.getAuditRemark()) ? request.getAuditRemark().trim() : "";
        Long reviewerId = managementScopeService.getCurrentUserId();
        LocalDateTime reviewedAt = LocalDateTime.now();
        room.setAuditStatus(request.getAuditStatus());
        room.setAuditRemark(auditRemark);
        room.setReviewedBy(reviewerId);
        room.setReviewedAt(reviewedAt);
        roomMapper.update(null, new LambdaUpdateWrapper<RoomEntity>()
            .eq(RoomEntity::getId, roomId)
            .set(RoomEntity::getAuditStatus, room.getAuditStatus())
            .set(RoomEntity::getAuditRemark, room.getAuditRemark())
            .set(RoomEntity::getReviewedBy, reviewerId)
            .set(RoomEntity::getReviewedAt, reviewedAt));
        return room;
    }

    public List<RoomOfferPriceResponse> listOfferPrices(Long roomId) {
        getById(roomId);
        return roomOfferPriceMapper.selectList(new LambdaQueryWrapper<RoomOfferPriceEntity>()
                .eq(RoomOfferPriceEntity::getRoomId, roomId)
                .orderByAsc(RoomOfferPriceEntity::getRentMode))
            .stream()
            .map(this::toOfferPriceResponse)
            .toList();
    }

    public RoomOfferPriceResponse saveOfferPrice(Long roomId, RoomOfferPriceRequest request) {
        getById(roomId);
        validateOfferPriceRequest(request);

        RoomOfferPriceEntity entity = roomOfferPriceMapper.selectOne(new LambdaQueryWrapper<RoomOfferPriceEntity>()
            .eq(RoomOfferPriceEntity::getRoomId, roomId)
            .eq(RoomOfferPriceEntity::getRentMode, request.getRentMode())
            .last("limit 1"));

        if (entity == null) {
            entity = new RoomOfferPriceEntity();
            entity.setRoomId(roomId);
            entity.setRentMode(request.getRentMode());
        }

        if (request.getIsDefaultDisplay() != null && request.getIsDefaultDisplay() == 1) {
            roomOfferPriceMapper.update(null, new LambdaUpdateWrapper<RoomOfferPriceEntity>()
                .eq(RoomOfferPriceEntity::getRoomId, roomId)
                .set(RoomOfferPriceEntity::getIsDefaultDisplay, 0));
        }

        entity.setMinPrice(request.getMinPrice());
        entity.setMaxPrice(request.getMaxPrice());
        entity.setIsDefaultDisplay(request.getIsDefaultDisplay());
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "ENABLED");

        if (entity.getId() == null) {
            roomOfferPriceMapper.insert(entity);
        } else {
            roomOfferPriceMapper.updateById(entity);
        }

        return toOfferPriceResponse(entity);
    }

    @Transactional
    public void delete(Long roomId) {
        getById(roomId);

        Long leaseCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, roomId));
        if (leaseCount != null && leaseCount > 0) {
            throw new BusinessException("该房间下仍有关联租约，不能删除");
        }

        Long readingCount = meterReadingMapper.selectCount(new LambdaQueryWrapper<MeterReadingEntity>()
            .eq(MeterReadingEntity::getRoomId, roomId));
        if (readingCount != null && readingCount > 0) {
            throw new BusinessException("该房间下仍有关联抄表记录，不能删除");
        }

        Long receivableCount = receivableItemMapper.selectCount(new LambdaQueryWrapper<ReceivableItemEntity>()
            .eq(ReceivableItemEntity::getRoomId, roomId));
        if (receivableCount != null && receivableCount > 0) {
            throw new BusinessException("该房间下仍有关联应收项，不能删除");
        }

        roomMapper.deleteById(roomId);
    }

    private Page<RoomEntity> buildRoomPage(RoomPageQuery query, boolean publicOnly) {
        long pageNum = query.getPageNum() <= 0 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() <= 0 ? 10 : query.getPageSize();
        Long scopedPropertyId = publicOnly ? query.getPropertyId() : resolveQueryPropertyScope(query.getPropertyId());
        List<Long> matchedPropertyIds = findMatchedPropertyIds(query.getKeyword());

        if (!publicOnly && managementScopeService.isLandlord() && scopedPropertyId == null) {
            return new Page<>(pageNum, pageSize);
        }

        LambdaQueryWrapper<RoomEntity> wrapper = new LambdaQueryWrapper<RoomEntity>()
            .eq(scopedPropertyId != null, RoomEntity::getPropertyId, scopedPropertyId)
            .eq(StringUtils.hasText(query.getRoomType()), RoomEntity::getRoomType, query.getRoomType())
            .eq(StringUtils.hasText(query.getStatus()), RoomEntity::getStatus, query.getStatus())
            .eq(publicOnly, RoomEntity::getAuditStatus, "APPROVED")
            .and(StringUtils.hasText(query.getKeyword()), q -> {
                q.like(RoomEntity::getRoomNo, query.getKeyword())
                    .or()
                    .like(RoomEntity::getRoomType, query.getKeyword())
                    .or()
                    .like(RoomEntity::getRemark, query.getKeyword());
                if (!matchedPropertyIds.isEmpty()) {
                    q.or().in(RoomEntity::getPropertyId, matchedPropertyIds);
                }
            })
            .orderByDesc(RoomEntity::getId);

        return roomMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    private List<AdminRoomItemResponse> mapAdminRooms(List<RoomEntity> rooms) {
        if (rooms.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, PropertyEntity> propertyMap = loadPropertyMap(rooms);
        Map<Long, List<RoomImageEntity>> roomImageMap = loadRoomImageMap(rooms);
        Map<Long, RoomOfferPriceEntity> displayOfferPriceMap = loadDisplayOfferPriceMap(rooms);

        return rooms.stream()
            .map(room -> {
                PropertyEntity property = propertyMap.get(room.getPropertyId());
                List<RoomImageEntity> roomImages = roomImageMap.getOrDefault(room.getId(), List.of());
                RoomOfferPriceEntity offerPrice = displayOfferPriceMap.get(room.getId());
                return new AdminRoomItemResponse(
                    room.getId(),
                    room.getPropertyId(),
                    property == null ? "" : property.getName(),
                    room.getRoomNo(),
                    room.getFloorNo(),
                    formatDecimal(room.getArea()),
                    room.getRoomType(),
                    room.getStatus(),
                    defaultString(room.getAuditStatus()),
                    defaultString(room.getAuditRemark()),
                    resolveCoverImageUrl(room, roomImages),
                    resolveCoverThumbnailUrl(room, roomImages),
                    toImageUrls(roomImages),
                    formatOfferLabel(offerPrice),
                    defaultString(room.getContactPhone()),
                    room.getRemark()
                );
            })
            .toList();
    }

    private List<PublicRoomItemResponse> mapPublicRooms(List<RoomEntity> rooms) {
        if (rooms.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, PropertyEntity> propertyMap = loadPropertyMap(rooms);
        Map<Long, List<RoomImageEntity>> roomImageMap = loadRoomImageMap(rooms);
        Map<Long, RoomOfferPriceEntity> displayOfferPriceMap = loadDisplayOfferPriceMap(rooms);

        return rooms.stream()
            .map(room -> {
                PropertyEntity property = propertyMap.get(room.getPropertyId());
                List<RoomImageEntity> roomImages = roomImageMap.getOrDefault(room.getId(), List.of());
                RoomOfferPriceEntity offerPrice = displayOfferPriceMap.get(room.getId());
                return new PublicRoomItemResponse(
                    room.getId(),
                    room.getPropertyId(),
                    property == null ? "" : property.getName(),
                    room.getRoomNo(),
                    room.getRoomType(),
                    formatDecimal(room.getArea()),
                    room.getStatus(),
                    resolveCoverImageUrl(room, roomImages),
                    resolveCoverThumbnailUrl(room, roomImages),
                    toImageUrls(roomImages),
                    offerPrice == null ? null : new YearOfferPriceResponse(
                        formatDecimal(offerPrice.getMinPrice()),
                        formatDecimal(offerPrice.getMaxPrice()),
                        formatOfferLabel(offerPrice)
                    )
                );
            })
            .toList();
    }

    private Map<Long, PropertyEntity> loadPropertyMap(List<RoomEntity> rooms) {
        return propertyMapper.selectBatchIds(rooms.stream().map(RoomEntity::getPropertyId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(PropertyEntity::getId, Function.identity()));
    }

    private Map<Long, List<RoomImageEntity>> loadRoomImageMap(List<RoomEntity> rooms) {
        return roomImageMapper.selectList(new LambdaQueryWrapper<RoomImageEntity>()
                .in(RoomImageEntity::getRoomId, rooms.stream().map(RoomEntity::getId).toList())
                .orderByAsc(RoomImageEntity::getSortNo)
                .orderByAsc(RoomImageEntity::getId))
            .stream()
            .collect(Collectors.groupingBy(RoomImageEntity::getRoomId));
    }

    private Map<Long, RoomOfferPriceEntity> loadDisplayOfferPriceMap(List<RoomEntity> rooms) {
        Map<Long, List<RoomOfferPriceEntity>> groupedOfferPrices = roomOfferPriceMapper.selectList(new LambdaQueryWrapper<RoomOfferPriceEntity>()
                .in(RoomOfferPriceEntity::getRoomId, rooms.stream().map(RoomEntity::getId).toList())
                .eq(RoomOfferPriceEntity::getStatus, "ENABLED")
                .orderByDesc(RoomOfferPriceEntity::getIsDefaultDisplay)
                .orderByAsc(RoomOfferPriceEntity::getId))
            .stream()
            .collect(Collectors.groupingBy(RoomOfferPriceEntity::getRoomId));

        Map<Long, RoomOfferPriceEntity> displayOfferPriceMap = new HashMap<>();
        groupedOfferPrices.forEach((roomId, offerPrices) -> displayOfferPriceMap.put(roomId, pickDisplayOfferPrice(offerPrices)));
        return displayOfferPriceMap;
    }

    private RoomOfferPriceEntity pickDisplayOfferPrice(List<RoomOfferPriceEntity> offerPrices) {
        if (offerPrices == null || offerPrices.isEmpty()) {
            return null;
        }

        return offerPrices.stream()
            .filter(item -> item.getIsDefaultDisplay() != null && item.getIsDefaultDisplay() == 1)
            .findFirst()
            .orElseGet(() -> offerPrices.stream()
                .filter(item -> "YEAR".equals(item.getRentMode()))
                .findFirst()
                .orElse(offerPrices.get(0)));
    }

    private void fillRoom(RoomEntity room, RoomUpsertRequest request, Long propertyId, String coverImageUrl) {
        room.setPropertyId(propertyId);
        room.setRoomNo(request.getRoomNo());
        room.setFloorNo(request.getFloorNo());
        room.setArea(request.getArea());
        room.setRoomType(request.getRoomType());
        room.setStatus(normalizeRoomStatus(request.getStatus()));
        room.setCoverImageUrl(StringUtils.hasText(coverImageUrl) ? coverImageUrl : null);
        room.setContactPhone(normalizeContactPhone(request.getContactPhone()));
        room.setRemark(request.getRemark());
    }

    private void validatePropertyExists(Long propertyId) {
        if (propertyMapper.selectById(propertyId) == null) {
            throw new BusinessException("房屋信息不存在");
        }
        managementScopeService.getAccessibleProperty(propertyId);
    }

    private void ensureRoomUnique(Long propertyId, String roomNo, Long excludedRoomId) {
        RoomEntity existingRoom = roomMapper.selectOne(new LambdaQueryWrapper<RoomEntity>()
            .eq(RoomEntity::getPropertyId, propertyId)
            .eq(RoomEntity::getRoomNo, roomNo)
            .last("limit 1"));

        if (existingRoom != null && !Objects.equals(existingRoom.getId(), excludedRoomId)) {
            throw new BusinessException("同一房源下房号不能重复");
        }
    }

    private void validateOfferPriceRequest(RoomOfferPriceRequest request) {
        if (!SUPPORTED_RENT_MODES.contains(request.getRentMode())) {
            throw new BusinessException("展示价计费方式仅支持 YEAR、MONTH、DAY");
        }
        if (request.getMinPrice().compareTo(BigDecimal.ZERO) < 0 || request.getMaxPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("展示价不能小于 0");
        }
        if (request.getMinPrice().compareTo(request.getMaxPrice()) > 0) {
            throw new BusinessException("最低展示价不能大于最高展示价");
        }
    }

    private RoomOfferPriceResponse toOfferPriceResponse(RoomOfferPriceEntity entity) {
        return new RoomOfferPriceResponse(
            entity.getId(),
            entity.getRoomId(),
            entity.getRentMode(),
            formatDecimal(entity.getMinPrice()),
            formatDecimal(entity.getMaxPrice()),
            entity.getIsDefaultDisplay(),
            entity.getStatus()
        );
    }

    private String formatOfferLabel(RoomOfferPriceEntity offerPrice) {
        if (offerPrice == null) {
            return "";
        }
        String suffix = StringUtils.hasText(offerPrice.getRentMode()) ? "/" + offerPrice.getRentMode() : "";
        return formatDecimal(offerPrice.getMinPrice()) + "-" + formatDecimal(offerPrice.getMaxPrice()) + suffix;
    }

    private PublicRoomOfferPriceResponse toPublicOfferPriceResponse(RoomOfferPriceEntity offerPrice) {
        return new PublicRoomOfferPriceResponse(
            offerPrice.getRentMode(),
            rentModeLabel(offerPrice.getRentMode()),
            formatDecimal(offerPrice.getMinPrice()),
            formatDecimal(offerPrice.getMaxPrice()),
            formatDecimal(offerPrice.getMinPrice()) + "-" + formatDecimal(offerPrice.getMaxPrice()) + "/" + rentModeLabel(offerPrice.getRentMode())
        );
    }

    private String formatDecimal(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private RoomImagesSnapshot normalizeRoomImages(List<String> requestedImageUrls, String requestedCoverImageUrl) {
        List<String> imageUrls = new ArrayList<>();
        if (requestedImageUrls != null) {
            for (String imageUrl : requestedImageUrls) {
                String normalizedImageUrl = imageUrl == null ? "" : imageUrl.trim();
                if (!StringUtils.hasText(normalizedImageUrl) || imageUrls.contains(normalizedImageUrl)) {
                    continue;
                }
                imageUrls.add(normalizedImageUrl);
            }
        }

        String normalizedCoverImageUrl = requestedCoverImageUrl == null ? "" : requestedCoverImageUrl.trim();
        if (StringUtils.hasText(normalizedCoverImageUrl) && !imageUrls.contains(normalizedCoverImageUrl)) {
            imageUrls.add(0, normalizedCoverImageUrl);
        }
        if (!StringUtils.hasText(normalizedCoverImageUrl) && !imageUrls.isEmpty()) {
            normalizedCoverImageUrl = imageUrls.get(0);
        }

        return new RoomImagesSnapshot(List.copyOf(imageUrls), normalizedCoverImageUrl);
    }

    private void replaceRoomImages(Long roomId, List<String> imageUrls, String coverImageUrl) {
        roomImageMapper.delete(new LambdaQueryWrapper<RoomImageEntity>()
            .eq(RoomImageEntity::getRoomId, roomId));

        if (imageUrls.isEmpty()) {
            return;
        }

        for (int index = 0; index < imageUrls.size(); index++) {
            String imageUrl = imageUrls.get(index);
            RoomImageEntity entity = new RoomImageEntity();
            entity.setRoomId(roomId);
            entity.setFileUrl(imageUrl);
            entity.setSortNo(index);
            entity.setIsCover(Objects.equals(imageUrl, coverImageUrl) ? 1 : 0);
            roomImageMapper.insert(entity);
        }
    }

    private String resolveCoverImageUrl(RoomEntity room, List<RoomImageEntity> roomImages) {
        if (StringUtils.hasText(room.getCoverImageUrl())) {
            return room.getCoverImageUrl();
        }
        if (roomImages == null || roomImages.isEmpty()) {
            return "";
        }
        return defaultString(roomImages.get(0).getFileUrl());
    }

    private List<String> toImageUrls(List<RoomImageEntity> roomImages) {
        if (roomImages == null || roomImages.isEmpty()) {
            return List.of();
        }
        return roomImages.stream()
            .map(RoomImageEntity::getFileUrl)
            .filter(StringUtils::hasText)
            .toList();
    }

    private String resolveCoverThumbnailUrl(RoomEntity room, List<RoomImageEntity> roomImages) {
        return localFileStorageService.resolveThumbnailUrl(resolveCoverImageUrl(room, roomImages));
    }

    private String rentModeLabel(String rentMode) {
        if ("YEAR".equals(rentMode)) {
            return "年";
        }
        if ("MONTH".equals(rentMode)) {
            return "月";
        }
        if ("DAY".equals(rentMode)) {
            return "日";
        }
        return rentMode;
    }

    private Long resolvePropertyId(Long requestedPropertyId) {
        if (managementScopeService.isLandlord()) {
            Long propertyId = managementScopeService.findCurrentLandlordPropertyId();
            if (propertyId == null) {
                throw new BusinessException("请先创建房源，再维护房间");
            }
            return propertyId;
        }
        if (requestedPropertyId == null) {
            throw new BusinessException("房屋信息不能为空");
        }
        return requestedPropertyId;
    }

    private Long resolveQueryPropertyScope(Long requestedPropertyId) {
        if (managementScopeService.isLandlord()) {
            return managementScopeService.findCurrentLandlordPropertyId();
        }
        return requestedPropertyId;
    }

    private void applyInitialAudit(RoomEntity room) {
        if (managementScopeService.isAdmin()) {
            room.setAuditStatus("APPROVED");
            room.setReviewedBy(managementScopeService.getCurrentUserId());
            room.setReviewedAt(LocalDateTime.now());
            return;
        }
        resetAuditToPending(room);
    }

    private void resetAuditToPending(RoomEntity room) {
        room.setAuditStatus("PENDING");
        room.setAuditRemark("");
        room.setReviewedBy(null);
        room.setReviewedAt(null);
    }

    private void validateAuditStatus(String auditStatus) {
        if (!SUPPORTED_AUDIT_STATUSES.contains(auditStatus)) {
            throw new BusinessException("审核状态仅支持 PENDING、APPROVED、REJECTED");
        }
    }

    private void validateStatusAgainstLeases(Long roomId, String targetStatus) {
        Long activeCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, roomId)
            .eq(LeaseEntity::getStatus, "ACTIVE"));
        if (activeCount != null && activeCount > 0) {
            if (!"OCCUPIED".equals(targetStatus)) {
                throw new BusinessException("当前房间存在生效中的租约，状态仅允许为 OCCUPIED");
            }
            return;
        }

        Long pendingCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, roomId)
            .eq(LeaseEntity::getStatus, "PENDING"));
        if (pendingCount != null && pendingCount > 0 && !"RESERVED".equals(targetStatus)) {
            throw new BusinessException("当前房间存在待生效租约，状态仅允许为 RESERVED");
        }

        Long unfinishedCount = leaseMapper.selectCount(new LambdaQueryWrapper<LeaseEntity>()
            .eq(LeaseEntity::getRoomId, roomId)
            .notIn(LeaseEntity::getStatus, List.of("ENDED", "TERMINATED")));
        if (unfinishedCount != null && unfinishedCount > 0) {
            throw new BusinessException("当前房间存在未完结租约，请先处理租约状态");
        }
    }

    private String normalizeRoomStatus(String roomStatus) {
        if (!StringUtils.hasText(roomStatus)) {
            throw new BusinessException("房间状态不能为空");
        }
        String normalized = roomStatus.trim().toUpperCase();
        if (!SUPPORTED_ROOM_STATUSES.contains(normalized)) {
            throw new BusinessException("房间状态仅支持 VACANT、RESERVED、OCCUPIED");
        }
        return normalized;
    }

    private List<Long> findMatchedPropertyIds(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return propertyMapper.selectList(new LambdaQueryWrapper<PropertyEntity>()
                .like(PropertyEntity::getName, keyword)
                .or()
                .like(PropertyEntity::getAddress, keyword))
            .stream()
            .map(PropertyEntity::getId)
            .toList();
    }

    private String normalizeContactPhone(String contactPhone) {
        if (!StringUtils.hasText(contactPhone)) {
            return null;
        }
        String normalized = contactPhone.trim();
        if (!normalized.matches("^\\d{6,20}$")) {
            throw new BusinessException("联系电话格式不正确");
        }
        return normalized;
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private record RoomImagesSnapshot(List<String> imageUrls, String coverImageUrl) {
    }
}

