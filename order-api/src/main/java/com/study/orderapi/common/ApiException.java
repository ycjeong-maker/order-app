package com.study.orderapi.common;

import org.springframework.http.HttpStatus;

/** 의도한 실패(로그인 실패, 상품 없음 등)를 HTTP 상태코드와 함께 표현하는 예외 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
