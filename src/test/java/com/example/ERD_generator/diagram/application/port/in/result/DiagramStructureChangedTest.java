package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("다이어그램 구조 변경 결과")
class DiagramStructureChangedTest {

    @Test
    @DisplayName("변경 결과를 합치면 앞선 결과와 뒤의 결과가 모두 남는다")
    void shouldMergeChangesWithoutLosingEarlierResults() {
        DiagramNodeView addedNode = node("added");
        DiagramNodeView changedNode = node("changed");
        DiagramStructureChanged first = DiagramStructureChanged.created(
                List.of(addedNode),
                List.of()
        );
        DiagramStructureChanged second = new DiagramStructureChanged(
                List.of(),
                List.of(changedNode),
                List.of("removed-node"),
                List.of(),
                List.of(),
                List.of("removed-edge")
        );

        DiagramStructureChanged merged = first.merge(second);

        assertThat(merged.addedNodes()).containsExactly(addedNode);
        assertThat(merged.changedNodes()).containsExactly(changedNode);
        assertThat(merged.removedNodeIds()).containsExactly("removed-node");
        assertThat(merged.disconnectedEdgeIds()).containsExactly("removed-edge");
    }

    @Test
    @DisplayName("변경 내용이 하나도 없을 때만 비어 있는 결과로 판단한다")
    void shouldReportEmptyOnlyWhenEveryChangeCollectionIsEmpty() {
        assertThat(DiagramStructureChanged.empty().isEmpty()).isTrue();
        assertThat(DiagramStructureChanged.created(
                List.of(node("added")),
                List.of()
        ).isEmpty()).isFalse();
    }

    private DiagramNodeView node(String id) {
        return new DiagramNodeView(
                id,
                id,
                0,
                0,
                "ENTITY",
                new DiagramNodeStyleView(
                        "RECTANGLE",
                        "#ffffff",
                        "#000000",
                        120,
                        60
                )
        );
    }
}
