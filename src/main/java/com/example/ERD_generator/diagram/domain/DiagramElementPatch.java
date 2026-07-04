package com.example.ERD_generator.diagram.domain;

import java.util.List;

/**
 * 단일 다이어그램 요소 변경 결과를 나타내는 값 객체이다.
 * <p>
 * node 하나와 그 node에 연결될 edge 목록을 묶어 생성/수정/삭제 orchestration에서
 * 일관된 변경 단위로 다루기 위해 존재한다.
 */
public record DiagramElementPatch(
        DiagramNode node,
        List<DiagramEdge> edges
) {
}
