package com.example.ERD_generator.user.workSpace.workSpaceLine.dto;

/**
 * 가상 스크롤이나 부분 조회에서 필요한 라인 필드만 담는 읽기 전용 DTO이다.
 *
 * @param lineId 라인 id
 * @param sortKey 라인 정렬 키
 * @param content 라인 문자열
 * @param indent 들여쓰기 깊이
 */
public record WorkSpaceLineSliceRow(
        String lineId,
        long sortKey,
        String content,
        int indent
) {
}
