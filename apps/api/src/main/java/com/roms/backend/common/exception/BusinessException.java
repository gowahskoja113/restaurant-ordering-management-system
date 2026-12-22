package com.roms.backend.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Vi phạm quy tắc nghiệp vụ. Message được trả thẳng cho client. */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }
}
