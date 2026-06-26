package com.example.ERD_generator.controller.workspace.dto;

public record WorkSpaceLinePayload(
        String lineId,
        int lineNumber,
        long sortKey,
        String content,
        int indent
) {
}
