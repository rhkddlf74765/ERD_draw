package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 라인을 생성하거나 기존 라인을 갱신할 때 사용하는 요청 DTO이다.
 *
 * @param lineId 갱신 대상 라인 id, 새 라인 생성 요청에서는 null일 수 있음
 * @param lineNumber 에디터에서 사용자가 편집한 라인 번호
 * @param content 사용자가 입력한 DSL 문자열
 * @param indent 라인의 들여쓰기 깊이
 */
public record UpsertLineRequest(
        @Schema(description = "line id", example = "line-123")
        String lineId,
        @Schema(description = "Line number in the editor", example = "3")
        Integer lineNumber,
        @Schema(description = "DSL content entered by the user", example = "Entity A")
        String content,
        @Schema(description = "Indent level", example = "0")
        Integer indent
) {
    /**
     * 테스트나 단순 호출에서 라인 번호와 문자열만으로 요청을 만든다.
     *
     * @param lineNumber 에디터 라인 번호
     * @param content DSL 문자열
     */
    public UpsertLineRequest(Integer lineNumber, String content) {
        this(null, lineNumber, content, null);
    }

    /**
     * 저장된 문자열과 요청 문자열이 같은지 trim 처리 후 비교한다.
     *
     * @param savedContent 저장되어 있던 라인 문자열
     * @return trim 후 같은 문자열인지 여부
     */
    public boolean hasSameContent(String savedContent) {
        return trim(content).equals(trim(savedContent));
    }

    /**
     * 요청 문자열이 비어 있는지 trim 처리 후 확인한다.
     *
     * @return 빈 문자열 여부
     */
    public boolean isContentBlank() {
        return trim(content).isBlank();
    }

    /**
     * null을 빈 문자열로 보정하고 앞뒤 공백을 제거한다.
     *
     * @param value 보정할 문자열
     * @return trim된 문자열
     */
    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
