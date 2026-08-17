package com.example.ERD_generator.diagram.domain.common.layout.strategy;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutInput;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.layout.LayoutNode;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GridLayoutStrategyTest {

    @Test
    void shouldArrangeNodesWithoutOverlapUsingLargestNodeDimensions() {
        LayoutNode first = node("first", 100, 50);
        LayoutNode second = node("second", 200, 80);
        LayoutNode third = node("third", 120, 60);

        DiagramLayoutResult result = new GridLayoutStrategy(2).calculate(
                new DiagramLayoutInput(List.of(first, second, third), List.of())
        );

        DiagramPosition firstPosition = result.positions().get(first.id());
        DiagramPosition secondPosition = result.positions().get(second.id());
        DiagramPosition thirdPosition = result.positions().get(third.id());

        assertThat(secondPosition.x() - firstPosition.x())
                .isGreaterThanOrEqualTo(200);
        assertThat(thirdPosition.y() - firstPosition.y())
                .isGreaterThanOrEqualTo(80);
    }

    @Test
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
    void shouldReturnEmptyResultWhenDiagramHasNoNodes() {
        DiagramLayoutResult result = new GridLayoutStrategy().calculate(
                new DiagramLayoutInput(List.of(), List.of())
        );

        assertThat(result.positions()).isEmpty();
    }

    @Test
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
