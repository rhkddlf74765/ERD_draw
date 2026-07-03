package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 라인 삭제 요청 DTO이다.
 *
 * @param lineId 삭제할 라인 id
 */
public record DeleteLineRequest(
        @Schema(description = "line id", example = "line-123")
        String lineId
) {
    /**
     * 라인 id가 비어 있지 않은지 검증하고 앞뒤 공백을 제거한다.
     */
    public DeleteLineRequest {
        if (lineId == null || lineId.isBlank()) {
            throw new IllegalArgumentException("line id is required");
        }
        lineId = lineId.trim();
    }
}
