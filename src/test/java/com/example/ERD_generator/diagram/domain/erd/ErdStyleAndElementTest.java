package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.style.EdgeLineType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("ERD 노드·엣지와 스타일")
class ErdStyleAndElementTest {

    @Test
    @DisplayName("노드의 이름·위치·스타일을 바꾸면 바뀐 값이 반영된다")
    void nodeCanRenameMoveAndChangeStyle() {
        ErDiagramNode node = node("node-1", ErdNodeType.ENTITY);
        ErdNodeStyle changedStyle = new ErdNodeStyle(
                ErdNodeShape.CIRCLE, "#ffffff", "#111111", 80, 80
        );

        node.rename("Customer");
        node.moveTo(new DiagramPosition(10, 20));
        node.applyStyle(changedStyle);

        assertThat(node.displayName()).isEqualTo("Customer");
        assertThat(node.getPosition()).isEqualTo(new DiagramPosition(10, 20));
        assertThat(node.getStyle()).isEqualTo(changedStyle);
    }

    @Test
    @DisplayName("엣지는 양 끝 노드를 순서와 관계없이 연결된 것으로 판단하고, 방향과 라벨을 바꿀 수 있다")
    void edgeConnectsNodesRegardlessOfArgumentOrderAndCanChangeMetadata() {
        DiagramNodeId source = DiagramNodeId.of("source");
        DiagramNodeId target = DiagramNodeId.of("target");
        ErDiagramEdge edge = new ErDiagramEdge(
                DiagramEdgeId.of("edge-1"), source, target,
                EdgeDirection.UNDIRECTED, EdgeLabels.EMPTY, ErdEdgeStyle.defaultStyle()
        );

        edge.changeDirection(EdgeDirection.SOURCE_TO_TARGET);
        edge.changeLabels(new EdgeLabels("1", "owns", "N"));

        assertThat(edge.connects(source)).isTrue();
        assertThat(edge.connects(target, source)).isTrue();
        assertThat(edge.connects(DiagramNodeId.of("other"))).isFalse();
        assertThat(edge.getDirection()).isEqualTo(EdgeDirection.SOURCE_TO_TARGET);
        assertThat(edge.getLabels().middle()).isEqualTo("owns");
    }

    @Test
    @DisplayName("노드 스타일은 색이 비어 있거나 크기가 음수 또는 NaN이면 만들 수 없다")
    void erdNodeStyleValidatesColorsAndDimensions() {
        assertThatThrownBy(() -> new ErdNodeStyle(
                ErdNodeShape.RECTANGLE, " ", "#000000", 100, 50
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErdNodeStyle(
                ErdNodeShape.RECTANGLE, "#ffffff", "#000000", -1, 50
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErdNodeStyle(
                ErdNodeShape.RECTANGLE, "#ffffff", "#000000", 100, Double.NaN
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("스타일 정책은 모든 노드 타입을 지원하고, 타입에 허용되지 않은 모양은 거부한다")
    void stylePolicyRejectsShapeNotAllowedForNodeType() {
        ErdNodeStylePolicy policy = new ErdNodeStylePolicy();
        ErdNodeStyle invalid = new ErdNodeStyle(
                ErdNodeShape.DIAMOND, "#ffffff", "#000000", 100, 50
        );

        assertThat(policy.supportedTypes()).containsExactlyInAnyOrder(ErdNodeType.values());
        assertThatThrownBy(() -> policy.validate(ErdNodeType.ENTITY, invalid))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("엣지 스타일의 기본값은 검은 실선 두께 1이고, 두께가 0 이하이면 만들 수 없다")
    void edgeStyleProvidesDefaultAndRejectsNonPositiveWidth() {
        assertThat(ErdEdgeStyle.defaultStyle()).isEqualTo(
                new ErdEdgeStyle(EdgeLineType.SOLID, "#000000", 1.0)
        );
        assertThatThrownBy(() -> new ErdEdgeStyle(EdgeLineType.SOLID, "#000000", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ErDiagramNode node(String id, ErdNodeType type) {
        return new ErDiagramNode(
                DiagramNodeId.of(id), type, "initial",
                DiagramPosition.ORIGIN, ErdNodeStyle.defaultOf(type)
        );
    }
}
