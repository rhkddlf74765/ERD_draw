package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.response;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * 클라이언트가 라인을 표시하는 데 필요한 상태를 담는 응답 DTO이다.
 *
 * @param lineId 라인 id
 * @param lineNumber 에디터 표시 순서
 * @param sortKey 라인 정렬 키
 * @param content 라인 문자열
 * @param indent 들여쓰기 깊이
 * @param elementType 연결된 스키마 요소 타입
 */
public record WorkSpaceLineResponse(
        String lineId,
        int lineNumber,
        long sortKey,
        String content,
        int indent,
        EntryType elementType
) {
}
