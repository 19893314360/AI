package com.rental.system.modules.file.service;

import com.rental.system.common.exception.BusinessException;
import com.rental.system.config.StorageProperties;
import com.rental.system.modules.file.dto.ImageUploadResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalFileStorageService {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final DateTimeFormatter DATE_FOLDER_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String UPLOAD_PREFIX = "/uploads/";

    private final StorageProperties storageProperties;

    public LocalFileStorageService(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    public ImageUploadResponse storeImage(MultipartFile file, MultipartFile thumbnailFile, String category) {
        validateImageFile(file, true);
        validateImageFile(thumbnailFile, false);

        String originalFilename = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "image.webp";
        String extension = extractExtension(originalFilename);
        String normalizedCategory = normalizeCategory(category);
        String dateFolder = LocalDate.now().format(DATE_FOLDER_FORMATTER);
        String fileKey = UUID.randomUUID().toString().replace("-", "");

        Path uploadDir = storageProperties.resolveUploadDir();
        Path targetDirectory = uploadDir.resolve(Path.of(normalizedCategory, dateFolder)).normalize();
        Path targetFile = targetDirectory.resolve(fileKey + extension).normalize();
        Path thumbnailTargetFile = buildThumbnailTargetFile(thumbnailFile, targetDirectory, fileKey, extension);

        ensureWithinUploadDir(uploadDir, targetFile);
        if (thumbnailTargetFile != null) {
            ensureWithinUploadDir(uploadDir, thumbnailTargetFile);
        }

        try {
            Files.createDirectories(targetDirectory);
            copyMultipartFile(file, targetFile);
            copyMultipartFile(thumbnailFile, thumbnailTargetFile);
        } catch (IOException ex) {
            throw new BusinessException("保存上传文件失败");
        }

        return new ImageUploadResponse(
            buildPublicUrl(uploadDir, targetFile),
            thumbnailTargetFile == null ? "" : buildPublicUrl(uploadDir, thumbnailTargetFile),
            originalFilename,
            file.getSize()
        );
    }

    public String resolveThumbnailUrl(String fileUrl) {
        if (!StringUtils.hasText(fileUrl) || !fileUrl.startsWith(UPLOAD_PREFIX)) {
            return fileUrl == null ? "" : fileUrl;
        }

        Path uploadDir = storageProperties.resolveUploadDir();
        String relativePath = fileUrl.substring(UPLOAD_PREFIX.length()).replace("/", java.io.File.separator);
        Path originalFile = uploadDir.resolve(relativePath).normalize();
        if (!originalFile.startsWith(uploadDir)) {
            return fileUrl;
        }

        Path thumbnailFile = buildThumbnailSibling(originalFile);
        if (!Files.exists(thumbnailFile)) {
            return fileUrl;
        }
        return buildPublicUrl(uploadDir, thumbnailFile);
    }

    private void validateImageFile(MultipartFile file, boolean required) {
        if (file == null || file.isEmpty()) {
            if (required) {
                throw new BusinessException("上传文件不能为空");
            }
            return;
        }

        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType) && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException("仅支持上传图片文件");
        }

        String originalFilename = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "image.webp";
        extractExtension(originalFilename);
    }

    private String normalizeCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return "common";
        }
        String normalizedCategory = category.trim().toLowerCase(Locale.ROOT);
        if (!normalizedCategory.matches("[a-z0-9_-]+")) {
            throw new BusinessException("上传分类不合法");
        }
        return normalizedCategory;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            throw new BusinessException("图片文件缺少扩展名");
        }

        String extension = filename.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("仅支持 jpg、jpeg、png、gif、webp 图片");
        }
        return extension;
    }

    private Path buildThumbnailTargetFile(MultipartFile thumbnailFile, Path targetDirectory, String fileKey, String fallbackExtension) {
        if (thumbnailFile == null || thumbnailFile.isEmpty()) {
            return null;
        }
        String thumbnailName = StringUtils.hasText(thumbnailFile.getOriginalFilename())
            ? thumbnailFile.getOriginalFilename()
            : "thumbnail" + fallbackExtension;
        String extension = extractExtension(thumbnailName);
        return targetDirectory.resolve(fileKey + "_thumb" + extension).normalize();
    }

    private Path buildThumbnailSibling(Path originalFile) {
        String filename = originalFile.getFileName().toString();
        int dotIndex = filename.lastIndexOf('.');
        String baseName = dotIndex >= 0 ? filename.substring(0, dotIndex) : filename;
        String extension = dotIndex >= 0 ? filename.substring(dotIndex) : "";
        return originalFile.resolveSibling(baseName + "_thumb" + extension);
    }

    private void copyMultipartFile(MultipartFile file, Path targetFile) throws IOException {
        if (file == null || file.isEmpty() || targetFile == null) {
            return;
        }
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void ensureWithinUploadDir(Path uploadDir, Path targetFile) {
        if (!targetFile.startsWith(uploadDir)) {
            throw new BusinessException("上传路径非法");
        }
    }

    private String buildPublicUrl(Path uploadDir, Path targetFile) {
        String relativePath = uploadDir.relativize(targetFile).toString().replace("\\", "/");
        return UPLOAD_PREFIX + relativePath;
    }
}
