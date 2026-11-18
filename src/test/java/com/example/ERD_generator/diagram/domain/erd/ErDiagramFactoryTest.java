package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("ERD 다이어그램 생성과 복원")
class ErDiagramFactoryTest {

    private final ErDiagramFactory factory = new ErDiagramFactory(new ErdNodeStylePolicy());

    @Test
    @DisplayName("새로 만든 ERD 다이어그램은 워크스페이스에 속하고 노드·엣지·바인딩이 비어 있다")
    void createsEmptyErdAggregateForWorkspace() {
        ErDiagram diagram = factory.create(7L);

        assertThat(diagram.getId()).isNull();
        assertThat(diagram.getWorkspaceId()).isEqualTo(7L);
        assertThat(diagram.getDiagramType()).isEqualTo(DiagramType.ER);
        assertThat(diagram.nodes()).isEmpty();
        assertThat(diagram.edges()).isEmpty();
        assertThat(diagram.bindingMappings()).isEmpty();
    }

    @Test
    @DisplayName("저장된 상태로 복원하면 ID·시각·노드·엣지·바인딩·사용자 스타일이 모두 그대로 복원된다")
    void restoresCompleteAggregateState() {
        DiagramNodeId entityId = DiagramNodeId.of("entity");
        DiagramNodeId attributeId = DiagramNodeId.of("attribute");
        ErdNodeStyle entityStyle = ErdNodeStyle.defaultOf(ErdNodeType.ENTITY);
        ErdNodeStyle customStyle = new ErdNodeStyle(
                ErdNodeShape.CIRCLE, "#eeeeee", "#111111", 90, 90
        );
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime updatedAt = createdAt.plusDays(1);

        ErDiagramRestoreState state = new ErDiagramRestoreState(
                1L, 7L, createdAt, updatedAt,
                List.of(
                        new ErDiagramRestoreState.NodeState(
                                entityId, ErdNodeType.ENTITY, "Customer",
                                new DiagramPosition(10, 20), entityStyle
                        ),
                        new ErDiagramRestoreState.NodeState(
                                attributeId, ErdNodeType.ATTRIBUTE, "id",
                                new DiagramPosition(30, 40), ErdNodeStyle.defaultOf(ErdNodeType.ATTRIBUTE)
                        )
                ),
                List.of(new ErDiagramRestoreState.EdgeState(
                        DiagramEdgeId.of("edge"), entityId, attributeId,
                        EdgeDirection.UNDIRECTED, EdgeLabels.EMPTY, ErdEdgeStyle.defaultStyle()
                )),
                Map.of(100L, entityId, 101L, attributeId),
                Map.of(ErdNodeType.ENTITY, customStyle)
        );

        ErDiagram restored = factory.restore(state);

        assertThat(restored.getId()).isEqualTo(1L);
        assertThat(restored.getCreatedAt()).isEqualTo(createdAt);
        assertThat(restored.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(restored.nodes()).extracting(ErDiagramNode::displayName)
                .containsExactly("Customer", "id");
        assertThat(restored.edges()).hasSize(1);
        assertThat(restored.bindingMappings()).containsEntry(100L, entityId);
        assertThat(restored.customStyleMappings()).containsEntry(ErdNodeType.ENTITY, customStyle);
    }

    @Test
    @DisplayName("복원 상태의 목록은 밖에서 수정할 수 없고, 복원 상태 없이는 복원할 수 없다")
    void restoreStateDefensivelyCopiesCollections() {
        ErDiagramRestoreState state = new ErDiagramRestoreState(
                1L, 7L, LocalDateTime.now(), LocalDateTime.now(),
                List.of(), List.of(), Map.of(), Map.of()
        );

        assertThatThrownBy(() -> state.nodes().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> factory.restore(null))
                .isInstanceOf(NullPointerException.class);
    }
}
