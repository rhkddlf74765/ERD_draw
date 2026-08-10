package com.example.ERD_generator.diagram.domain.common.layout;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.layout.strategy.GridLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GridLayoutStrategyTest {

    @Test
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
    void returnsEmptyResultForEmptyInput() {
        DiagramLayoutResult result = new GridLayoutStrategy().calculate(
                new DiagramLayoutInput(List.of(), List.of())
        );

        assertThat(result.positions()).isEmpty();
    }

    @Test
    void rejectsInvalidColumnCountAndNodeSize() {
        assertThatThrownBy(() -> new GridLayoutStrategy(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> node("n1", 0, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> node("n1", 10, Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void layoutInputAndResultDefensivelyCopyCollections() {
        List<LayoutNode> nodes = new ArrayList<>();
        nodes.add(node("n1", 100, 50));
        DiagramLayoutInput input = new DiagramLayoutInput(nodes, List.of());
        nodes.clear();

        assertThat(input.nodes()).hasSize(1);
        assertThatThrownBy(() -> input.nodes().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> new DiagramLayoutResult(Map.of(null, DiagramPosition.ORIGIN)))
                .isInstanceOf(NullPointerException.class);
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
