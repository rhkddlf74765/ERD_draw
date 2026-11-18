package com.example.ERD_generator.diagram.domain.common.layout.strategy;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutInput;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.layout.LayoutNode;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("격자 배치 전략")
class GridLayoutStrategyTest {

    @Test
    @DisplayName("가장 큰 노드 크기를 칸 크기로 삼아 열 수에 맞춰 노드를 배치한다")
    void arrangesNodesUsingLargestNodeSizeAndColumnCount() {
        LayoutNode first = node("n1", 100, 50);
        LayoutNode second = node("n2", 120, 60);
        LayoutNode third = node("n3", 80, 40);

        DiagramLayoutResult result = new GridLayoutStrategy(2).calculate(
                new DiagramLayoutInput(List.of(first, second, third), List.of())
        );

        assertThat(result.positions()).containsExactlyInAnyOrderEntriesOf(Map.of(
                first.id(), new DiagramPosition(80, 80),
                second.id(), new DiagramPosition(280, 80),
                third.id(), new DiagramPosition(80, 220)
        ));
    }

    @Test
    @DisplayName("한 줄의 열이 모두 차면 다음 노드는 새 줄에 배치한다")
    void shouldStartNewRowWhenColumnCapacityIsExceeded() {
        LayoutNode first = node("first", 100, 50);
        LayoutNode second = node("second", 100, 50);
        LayoutNode third = node("third", 100, 50);

        DiagramLayoutResult result = new GridLayoutStrategy(2).calculate(
                new DiagramLayoutInput(List.of(first, second, third), List.of())
        );

        assertThat(result.positions().get(first.id()).y())
                .isEqualTo(result.positions().get(second.id()).y());
        assertThat(result.positions().get(third.id()).y())
                .isGreaterThan(result.positions().get(first.id()).y());
    }

    @Test
    @DisplayName("노드가 없으면 빈 배치 결과를 반환한다")
    void shouldReturnEmptyResultWhenDiagramHasNoNodes() {
        DiagramLayoutResult result = new GridLayoutStrategy().calculate(
                new DiagramLayoutInput(List.of(), List.of())
        );

        assertThat(result.positions()).isEmpty();
    }

    @Test
    @DisplayName("열 수가 0 이하이면 생성할 수 없다")
    void shouldRejectNonPositiveColumnCount() {
        assertThatThrownBy(() -> new GridLayoutStrategy(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than 0");
    }

    private LayoutNode node(String id, double width, double height) {
        return new LayoutNode(
                DiagramNodeId.of(id),
                ErdNodeType.ENTITY,
                DiagramPosition.ORIGIN,
                width,
                height
        );
    }
}
