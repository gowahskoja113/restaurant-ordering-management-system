package com.roms.backend.common.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class QueryUtils {

    public static final char LIKE_ESCAPE = '\\';
    private static final int MAX_PAGE_SIZE = 100;

    private QueryUtils() {
    }

    /** Giới hạn page/size để client không thể kéo toàn bộ bảng trong một request. */
    public static Pageable page(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), sort);
    }

    /** Pattern cho LIKE '%keyword%', các ký tự đặc biệt của SQL Server được escape bằng {@link #LIKE_ESCAPE}. */
    public static String contains(String keyword) {
        return "%" + keyword.trim().toLowerCase().replaceAll("([\\\\%_\\[])", "\\\\$1") + "%";
    }
}
