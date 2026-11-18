package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("ERD 다이어그램 복원 후 동작")
class ErDiagramRestorationTest {

    @Test
    @DisplayName("저장된 상태로 복원한 ERD 다이어그램은 노드 이동 같은 도메인 동작을 이어서 수행할 수 있다")
    void shouldRestoreAggregateThatCanContinueExecutingDomainBehavior() {
        DiagramNodeId entityId = DiagramNodeId.of("entity");
        DiagramNodeId attributeId = DiagramNodeId.of("attribute");

        ErDiagramRestoreState state = new ErDiagramRestoreState(
                1L,
                10L,
                LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 2, 10, 0),
                List.of(
                        new ErDiagramRestoreState.NodeState(
                                entityId,
                                ErdNodeType.ENTITY,
                                "Customer",
                                DiagramPosition.ORIGIN,
                                ErdNodeStyle.defaultOf(ErdNodeType.ENTITY)
                        ),
                        new ErDiagramRestoreState.NodeState(
                                attributeId,
                                ErdNodeType.ATTRIBUTE,
                                "email",
                                DiagramPosition.ORIGIN,
                                ErdNodeStyle.defaultOf(ErdNodeType.ATTRIBUTE)
                        )
                ),
                List.of(
                        new ErDiagramRestoreState.EdgeState(
                                DiagramEdgeId.of("edge"),
                                entityId,
                                attributeId,
                                EdgeDirection.UNDIRECTED,
                                EdgeLabels.EMPTY,
                                ErdEdgeStyle.defaultStyle()
                        )
                ),
                Map.of(100L, entityId, 200L, attributeId),
                Map.of()
        );

        ErDiagram diagram = new ErDiagramFactory(
                new ErdNodeStylePolicy()
        ).restore(state);

        DiagramPosition destination = new DiagramPosition(200, 300);
        diagram.moveNode(new NodePositionChange(attributeId, destination));

        assertThat(diagram.nodes())
                .filteredOn(node -> node.getId().equals(attributeId))
                .singleElement()
                .extracting(ErDiagramNode::getPosition)
                .isEqualTo(destination);
    }

}
