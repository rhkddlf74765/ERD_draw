package com.example.ERD_generator.diagram;

import com.example.ERD_generator.diagram.domain.DiagramElementPatch;
import com.example.ERD_generator.diagram.domain.DiagramElementSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 다이어그램 source를 실제 node/edge patch로 조립하는 builder이다.
 * <p>
 * 위치 계산, node 생성, edge 생성을 한 곳에서 조합하되 외부 도메인 타입은 받지 않도록 하여
 * diagram 생성 계층을 순수한 입력 DTO 중심으로 유지하기 위해 존재한다.
 */
@Component
@RequiredArgsConstructor
public class ErdDiagramBuilder {

    private final ErdDiagramLayout layout;
    private final ErdDiagramNodeFactory nodeFactory;
    private final ErdDiagramEdgeFactory edgeFactory;

    /**
     * 단일 DiagramElementSource를 화면에 반영할 수 있는 DiagramElementPatch로 변환한다.
     */
    public DiagramElementPatch build(DiagramElementSource source, int order) {
        DiagramPosition position = layout.positionOf(source.nodeType(), order);
        return new DiagramElementPatch(
                nodeFactory.create(source, position),
                edgeFactory.create(source.edges())
        );
    }
}
