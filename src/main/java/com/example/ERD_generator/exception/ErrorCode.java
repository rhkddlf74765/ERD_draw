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
    DUPLICATE_ATTRIBUTE_NAME(HttpStatus.NOT_FOUND, "S005", "attribute name duplicated"),
    DUPLICATE_ENTITYTYPE_NAME(HttpStatus.NOT_FOUND, "S006", "entity name duplicated"),
    DUPLICATE_RELATIONSHIPTYPE_NAME(HttpStatus.NOT_FOUND, "S007", "relationshipType name duplicated"),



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
