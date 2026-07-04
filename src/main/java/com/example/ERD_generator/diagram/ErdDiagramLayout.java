package com.example.ERD_generator.diagram;

import com.example.ERD_generator.diagram.domain.DiagramNodeType;
import org.springframework.stereotype.Component;

/**
 * DiagramNodeType과 순서를 기준으로 기본 배치 위치를 계산하는 layout 정책이다.
 * <p>
 * 위치 계산을 node 생성과 분리해 layout 변경이 node/edge 변환 로직에 영향을 주지 않도록 하기 위해 존재한다.
 */
@Component
public class ErdDiagramLayout {

    /**
     * 노드 타입과 생성 순서를 기준으로 기본 위치와 크기를 반환한다.
     */
    public DiagramPosition positionOf(DiagramNodeType nodeType, int order) {
        return switch (nodeType) {
            case ENTITY -> new DiagramPosition(
                    40.0 + (order % 2) * 300.0,
                    40.0 + (order / 2) * 220.0,
                    240.0,
                    null
            );
            case RELATIONSHIP -> new DiagramPosition(
                    180.0 + (order % 2) * 300.0,
                    140.0 + (order / 2) * 220.0,
                    180.0,
                    120.0
            );
            case SINGLE_ATTRIBUTE, MULTIVALUED_ATTRIBUTE, COMPOSITE_ATTRIBUTE -> new DiagramPosition(
                    70.0 + (order % 3) * 220.0,
                    380.0 + (order / 3) * 140.0,
                    200.0,
                    90.0
            );
        };
    }
}
