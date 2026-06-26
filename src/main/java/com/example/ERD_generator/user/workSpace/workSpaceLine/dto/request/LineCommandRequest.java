package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * @param lineId
 * @param lineNumber
 * @param content
 * @param indent
 */
public record LineCommandRequest(
        @Schema(description = "Stable line id", example = "line-123")
        String lineId,
        @Schema(description = "Line number in the editor", example = "3")
        Integer lineNumber,
        /**
         * User Query
         */
        @Schema(description = "DSL content entered by the user", example = "Entity A")
        String content,
        @Schema(description = "Indent level", example = "0")
        Integer indent
) {
}
