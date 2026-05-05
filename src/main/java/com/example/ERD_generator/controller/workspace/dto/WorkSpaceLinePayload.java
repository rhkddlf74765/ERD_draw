package com.example.ERD_generator.controller.workspace.dto;

public record WorkSpaceLinePayload(
        int lineNumber,
        String content,
        int indent
) {
}
