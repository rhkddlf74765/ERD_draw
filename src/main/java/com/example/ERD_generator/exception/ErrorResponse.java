package com.example.ERD_generator.exception;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErrorResponse {

    private String message;
    private String code;
    private int status;
    private List<FieldError> errors;

    // 1. 일반적인 에러 발생 시 (message와 code만 필요할 때)
    private ErrorResponse(ErrorCode code) {
        this.message = code.getMessage();
        this.code = code.getCode();
        this.status = code.getStatus().value();
        this.errors = new ArrayList<>();
    }

    // 2. 상세 메시지를 직접 주입할 때 (e.getDetail() 등 활용)
    private ErrorResponse(ErrorCode code, String detail) {
        this.message = detail; // 전달받은 상세 메시지 사용
        this.code = code.getCode();
        this.status = code.getStatus().value();
        this.errors = new ArrayList<>();
    }

    // --- 정적 팩토리 메서드 ---
    public static ErrorResponse of(ErrorCode code) {
        return new ErrorResponse(code);
    }

    public static ErrorResponse of(ErrorCode code, String detail) {
        return new ErrorResponse(code, detail);
    }

    // 유효성 검증(@Valid) 실패 시 상세 정보를 담는 내부 클래스
    @Getter
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    public static class FieldError {
        private String field;
        private String value;
        private String reason;
    }
}
