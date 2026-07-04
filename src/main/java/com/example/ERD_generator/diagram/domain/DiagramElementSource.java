package com.example.ERD_generator.diagram.domain;

import com.example.ERD_generator.diagram.DiagramShape;
import java.util.List;

/**
 * DiagramNode와 연결 edge 생성을 위한 입력 source 값 객체이다.
 * <p>
 * diagram 생성 로직이 SchemaElement 같은 외부 도메인 타입에 의존하지 않고,
 * 이미 정규화된 노드 표현 정보만 받아 처리하도록 하기 위해 존재한다.
 */
public record DiagramElementSource(
        String nodeId,
        String label,
        DiagramNodeType nodeType,
        DiagramShape shape,
        boolean underlineLabel,
        boolean canHaveAttributeChildren,
        List<DiagramEdgeSource> edges
) {
}
