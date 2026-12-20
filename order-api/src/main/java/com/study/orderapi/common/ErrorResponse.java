package com.study.orderapi.common;

import java.time.LocalDateTime;

/** 모든 에러 응답의 공통 모양: {"code": "...", "message": "...", "timestamp": "..."} */
public record ErrorResponse(String code, String message, LocalDateTime timestamp) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, LocalDateTime.now());
    }
}
