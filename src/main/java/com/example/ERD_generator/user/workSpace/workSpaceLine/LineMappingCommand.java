package com.example.ERD_generator.user.workSpace.workSpaceLine;

/**
 * 라인과 스키마 요소 매핑을 변경할 때 필요한 입력 값을 담는 command 객체이다.
 *
 * @param workspaceId 워크스페이스 id
 * @param content 라인 문자열
 * @param lineNumber 에디터상의 라인 번호
 * @param currentElementId 현재 연결된 스키마 요소 id
 */
public record LineMappingCommand(
        Long workspaceId,
        String content,
        Integer lineNumber,
        Long currentElementId
) {
}
