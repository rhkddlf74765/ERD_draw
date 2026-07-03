package com.example.ERD_generator.controller.workspace.dto;

/**
 * 워크스페이스 응답이나 저장 요청에서 라인 표시 정보를 전달하기 위한 DTO이다.
 *
 * @param lineId 라인 id
 * @param lineNumber 에디터 표시 순서
 * @param sortKey 라인 정렬 키
 * @param content 라인 문자열
 * @param indent 들여쓰기 깊이
 */
public record WorkSpaceLinePayload(
        String lineId,
        int lineNumber,
        long sortKey,
        String content,
        int indent
) {
}
