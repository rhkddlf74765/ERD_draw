package com.example.ERD_generator.diagram.domain.common;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("다이어그램 공통 값 객체")
class CommonValueObjectTest {

    @Test
    @DisplayName("위치를 이동량만큼 옮기면 각 좌표에 이동량을 더한 새 위치가 된다")
    void positionCanMoveByDelta() {
        DiagramPosition moved = new DiagramPosition(10, 20).moveBy(-3, 4);

        assertThat(moved).isEqualTo(new DiagramPosition(7, 24));
        assertThat(DiagramPosition.ORIGIN).isEqualTo(new DiagramPosition(0, 0));
    }

    @Test
    @DisplayName("좌표가 NaN이나 무한대이면 위치를 만들 수 없다")
    void positionRejectsNonFiniteCoordinates() {
        assertThatThrownBy(() -> new DiagramPosition(Double.NaN, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DiagramPosition(0, Double.POSITIVE_INFINITY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("노드·엣지 ID는 null이나 공백으로 만들 수 없다")
    void identifiersRejectNullAndBlankValues() {
        assertThatThrownBy(() -> new DiagramNodeId(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DiagramEdgeId(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(DiagramNodeId.generate().value()).isNotBlank();
        assertThat(DiagramEdgeId.generate().value()).isNotBlank();
    }

    @Test
    @DisplayName("엣지 라벨은 앞뒤 공백을 지우고 null을 빈 문자열로 바꾸며, 라벨을 바꾸면 바뀐 값을 가진 라벨을 돌려준다")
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
    @DisplayName("엣지 방향에 따라 출발 쪽과 도착 쪽 화살표 표시 여부가 정해진다")
    void edgeDirectionReportsArrowSides() {
        assertThat(EdgeDirection.UNDIRECTED.hasSourceArrow()).isFalse();
        assertThat(EdgeDirection.UNDIRECTED.hasTargetArrow()).isFalse();
        assertThat(EdgeDirection.SOURCE_TO_TARGET.hasTargetArrow()).isTrue();
        assertThat(EdgeDirection.TARGET_TO_SOURCE.hasSourceArrow()).isTrue();
        assertThat(EdgeDirection.BIDIRECTIONAL.hasSourceArrow()).isTrue();
        assertThat(EdgeDirection.BIDIRECTIONAL.hasTargetArrow()).isTrue();
    }

    @Test
    @DisplayName("노드 위치 변경은 노드 ID와 새 위치가 모두 있어야 만들 수 있다")
    void nodePositionChangeRequiresBothValues() {
        DiagramNodeId nodeId = DiagramNodeId.of("node-1");

        assertThatThrownBy(() -> new NodePositionChange(null, DiagramPosition.ORIGIN))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new NodePositionChange(nodeId, null))
                .isInstanceOf(NullPointerException.class);
    }
}
