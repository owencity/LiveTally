package com.mnetplus.livetally.global.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** 도메인/애플리케이션 예외 베이스. status + 안정적인 code 를 함께 들고 다닌다. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
