package com.rental.system.common.api;

import java.util.List;

public record PageResponse<T>(List<T> list, long pageNum, long pageSize, long total) {

    public static <T> PageResponse<T> of(long pageNum, long pageSize, long total, List<T> list) {
        return new PageResponse<>(list, pageNum, pageSize, total);
    }
}

