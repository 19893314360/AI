package com.rental.system.modules.file.dto;

public record ImageUploadResponse(
    String url,
    String thumbnailUrl,
    String originalName,
    long size
) {
}
