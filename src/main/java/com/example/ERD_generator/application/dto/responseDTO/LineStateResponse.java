package com.example.ERD_generator.application.dto.responseDTO;

public record LineStateResponse(
        String lineId,
        int lineNumber,
        long sortKey,
        String content,
        int indent
) {
}
