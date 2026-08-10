package com.example.ERD_generator.diagram.domain.erd;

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
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErdStyleAndElementTest {

    @Test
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
