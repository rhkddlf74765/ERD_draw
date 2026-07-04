package com.example.ERD_generator.diagram;

import com.example.ERD_generator.diagram.domain.DiagramElementSource;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * DiagramElementSource와 위치 정보를 이용해 DiagramNode를 생성하는 factory이다.
 * <p>
 * node 생성 규칙을 builder에서 분리해 node 필드 구성 책임을 한 곳에 모으기 위해 존재한다.
 */
@Component
public class ErdDiagramNodeFactory {

    /**
     * source의 표현 정보와 layout 위치를 합쳐 DiagramNode를 생성한다.
     */
    public DiagramNode create(DiagramElementSource source, DiagramPosition position) {
        return new DiagramNode(
                source.nodeId(),
                source.label(),
                source.nodeType(),
                source.shape(),
                source.underlineLabel(),
                source.canHaveAttributeChildren(),
                position.x(),
                position.y(),
                position.w(),
                position.h(),
                List.of()
        );
    }
}
