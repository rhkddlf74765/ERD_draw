package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.user.WorkSpaceLine;

public record LineStateResponse(
        int lineNumber,
        String content,
        int indent
) {
    public static LineStateResponse from(WorkSpaceLine line) {
        return new LineStateResponse(
                line.getLineNumber(),
                line.getContent() == null ? "" : line.getContent(),
                line.getIndent()
        );
    }
}
