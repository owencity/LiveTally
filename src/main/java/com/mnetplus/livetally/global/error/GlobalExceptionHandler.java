package com.mnetplus.livetally.global.error;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 명시적 도메인 예외 → 정해진 status/code. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApi(ApiException e, HttpServletRequest req) {
        return ResponseEntity.status(e.getStatus())
                .body(ApiError.of(e.getStatus().value(), e.getCode(), e.getMessage(), req.getRequestURI()));
    }

    /** Bean Validation 실패 → 400. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e, HttpServletRequest req) {
        FieldError fe = e.getBindingResult().getFieldError();
        String msg = fe == null ? "요청이 올바르지 않습니다." : fe.getField() + ": " + fe.getDefaultMessage();
        return ResponseEntity.badRequest()
                .body(ApiError.of(400, "VALIDATION_ERROR", msg, req.getRequestURI()));
    }

    /** 깨진 JSON / 잘못된 타입(예: 잘못된 UUID) → 400. (500으로 새지 않게) */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException e, HttpServletRequest req) {
        return ResponseEntity.badRequest()
                .body(ApiError.of(400, "MALFORMED_REQUEST", "요청 본문을 해석할 수 없습니다.", req.getRequestURI()));
    }

    /** 쿼리/경로 파라미터 타입 불일치 → 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        String msg = e.getName() + " 값이 올바르지 않습니다.";
        return ResponseEntity.badRequest()
                .body(ApiError.of(400, "TYPE_MISMATCH", msg, req.getRequestURI()));
    }

    /**
     * DB 제약 위반(유니크 등)의 마지막 안전망 → 409.
     * 멱등성/이중사용 정상 경로는 서비스에서 흡수하므로, 여기로 오는 건 예기치 못한 케이스.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException e, HttpServletRequest req) {
        log.warn("Data integrity violation at {}: {}", req.getRequestURI(), e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(409, "DATA_CONFLICT", "요청이 현재 상태와 충돌합니다.", req.getRequestURI()));
    }

    /** 최종 폴백 → 500. 내부 메시지는 노출하지 않는다. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception e, HttpServletRequest req) {
        log.error("Unexpected error at {}", req.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiError.of(500, "INTERNAL_ERROR", "서버 내부 오류가 발생했습니다.", req.getRequestURI()));
    }
}
