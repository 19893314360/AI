package com.rental.system.modules.file;

import com.rental.system.common.api.ApiResponse;
import com.rental.system.modules.file.dto.ImageUploadResponse;
import com.rental.system.modules.file.service.LocalFileStorageService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/files")
public class AdminFileController {

    private final LocalFileStorageService localFileStorageService;

    public AdminFileController(LocalFileStorageService localFileStorageService) {
        this.localFileStorageService = localFileStorageService;
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImageUploadResponse> uploadImage(
        @RequestParam("file") MultipartFile file,
        @RequestParam(required = false) MultipartFile thumbnailFile,
        @RequestParam(required = false) String category
    ) {
        return ApiResponse.success(localFileStorageService.storeImage(file, thumbnailFile, category));
    }
}
