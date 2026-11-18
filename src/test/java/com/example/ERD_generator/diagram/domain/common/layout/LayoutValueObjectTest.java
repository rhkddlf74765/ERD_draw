package com.example.ERD_generator.diagram.domain.common.layout;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("레이아웃 값 객체")
class LayoutValueObjectTest {

    @Test
    @DisplayName("노드의 너비나 높이가 0 이하이거나 유한한 수가 아니면 생성할 수 없다")
    void rejectsInvalidNodeSize() {
        assertThatThrownBy(() -> node("n1", 0, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> node("n1", 10, Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("레이아웃 입력을 만든 뒤 원본 노드 리스트를 바꿔도 입력의 노드 목록은 바뀌지 않는다")
    void layoutInputIsNotAffectedBySourceListChange() {
        // given
        List<LayoutNode> nodes = new ArrayList<>();
        nodes.add(node("n1", 100, 50));
        DiagramLayoutInput input = new DiagramLayoutInput(nodes, List.of());

        // when
        nodes.clear();

        // then
        assertThat(input.nodes()).hasSize(1);
    }

    @Test
    @DisplayName("레이아웃 입력의 노드 목록은 외부에서 수정할 수 없다")
    void layoutInputNodesAreUnmodifiable() {
        // given
        DiagramLayoutInput input = new DiagramLayoutInput(
                List.of(node("n1", 100, 50)),
                List.of()
        );

        // when & then
        assertThatThrownBy(() -> input.nodes().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("레이아웃 결과는 노드 ID가 null인 위치 정보를 허용하지 않는다")
    void layoutResultRejectsNullNodeId() {
        // given
        Map<DiagramNodeId, DiagramPosition> positions = new HashMap<>();
        positions.put(null, DiagramPosition.ORIGIN);

        // when & then
        assertThatThrownBy(() -> new DiagramLayoutResult(positions))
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
