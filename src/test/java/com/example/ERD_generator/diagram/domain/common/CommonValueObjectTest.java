package com.example.ERD_generator.diagram.domain.common;

import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommonValueObjectTest {

    @Test
    void positionCanMoveByDelta() {
        DiagramPosition moved = new DiagramPosition(10, 20).moveBy(-3, 4);

        assertThat(moved).isEqualTo(new DiagramPosition(7, 24));
        assertThat(DiagramPosition.ORIGIN).isEqualTo(new DiagramPosition(0, 0));
    }

    @Test
    void positionRejectsNonFiniteCoordinates() {
        assertThatThrownBy(() -> new DiagramPosition(Double.NaN, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DiagramPosition(0, Double.POSITIVE_INFINITY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void identifiersRejectNullAndBlankValues() {
        assertThatThrownBy(() -> new DiagramNodeId(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DiagramEdgeId(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(DiagramNodeId.generate().value()).isNotBlank();
        assertThat(DiagramEdgeId.generate().value()).isNotBlank();
    }

    @Test
    void edgeLabelsNormalizeInputAndCreateChangedCopies() {
        EdgeLabels labels = new EdgeLabels(" source ", null, " target ");

        assertThat(labels.source()).isEqualTo("source");
        assertThat(labels.middle()).isEmpty();
        assertThat(labels.target()).isEqualTo("target");
        assertThat(labels.withSource("new").source()).isEqualTo("new");
        assertThat(labels.withmiddle(" center ").middle()).isEqualTo("center");
        assertThat(labels.withTarget(null).target()).isEmpty();
    }

    @Test
    void edgeDirectionReportsArrowSides() {
        assertThat(EdgeDirection.UNDIRECTED.hasSourceArrow()).isFalse();
        assertThat(EdgeDirection.UNDIRECTED.hasTargetArrow()).isFalse();
        assertThat(EdgeDirection.SOURCE_TO_TARGET.hasTargetArrow()).isTrue();
        assertThat(EdgeDirection.TARGET_TO_SOURCE.hasSourceArrow()).isTrue();
        assertThat(EdgeDirection.BIDIRECTIONAL.hasSourceArrow()).isTrue();
        assertThat(EdgeDirection.BIDIRECTIONAL.hasTargetArrow()).isTrue();
    }

    @Test
    void nodePositionChangeRequiresBothValues() {
        DiagramNodeId nodeId = DiagramNodeId.of("node-1");

        assertThatThrownBy(() -> new NodePositionChange(null, DiagramPosition.ORIGIN))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new NodePositionChange(nodeId, null))
                .isInstanceOf(NullPointerException.class);
    }
}
