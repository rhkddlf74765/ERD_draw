package com.example.ERD_generator.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    // 스키마 오류
    SCHEMA_NOT_FOUND(HttpStatus.NOT_FOUND, "S001", "schema not found"),
    PARENT_NOT_FOUND(HttpStatus.NOT_FOUND, "S002", "parent not found"),
    CHILD_NOT_FOUND(HttpStatus.NOT_FOUND, "S003", "child not found"),
    ATTRIBUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "S004", "attribute not found"),
    DUPLICATE_ATTRIBUTE_NAME(HttpStatus.CONFLICT, "S005", "attribute name duplicated"),
    DUPLICATE_ENTITYTYPE_NAME(HttpStatus.CONFLICT, "S006", "entity name duplicated"),
    DUPLICATE_RELATIONSHIPTYPE_NAME(HttpStatus.CONFLICT, "S007", "relationshipType name duplicated"),

    // 작업 공간 오류
    NOT_PRACTICE_WORKSPACE(HttpStatus.CONFLICT, "W001", "workspace is not a practice workspace"),

    // SQL 생성 오류
    UNSUPPORTED_SQL_DIALECT(HttpStatus.BAD_REQUEST, "D001", "unsupported sql dialect"),

    // 관계형 모델 변환 오류
    MISSING_PRIMARY_KEY(HttpStatus.BAD_REQUEST, "R001", "entity in a relationship has no primary key"),

    // 일반 오류
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "C001", "Invalid Input Value"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "C002", "Access Denied");


    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }
}
