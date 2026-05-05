package com.example.ERD_generator.application.dto.requestDTO;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 프론트에서 전달되는 값 객체
 * @param lineNumber
 * @param content
 */
public record LineCommandRequest(
        @Schema(description = "Line number in the editor", example = "3")
        Integer lineNumber,
        /**
         * User Query
         */
        @Schema(description = "DSL content entered by the user", example = "Entity A")
        String content
) {
}
