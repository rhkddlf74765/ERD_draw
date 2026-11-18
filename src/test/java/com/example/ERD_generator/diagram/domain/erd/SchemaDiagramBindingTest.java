package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("스키마 요소와 다이어그램 노드의 바인딩")
class SchemaDiagramBindingTest {

    @Test
    @DisplayName("스키마 요소에 노드를 바인딩하면 조회할 수 있고, 바인딩을 지우면 조회되지 않는다")
    void bindsFindsRequiresAndRemovesNodeId() {
        SchemaDiagramBinding binding = new SchemaDiagramBinding();
        DiagramNodeId nodeId = DiagramNodeId.of("node-1");

        binding.bind(10L, nodeId);

        assertThat(binding.findNodeId(10L)).isEqualTo(nodeId);
        assertThat(binding.requireNodeId(10L)).isEqualTo(nodeId);
        assertThat(binding.mappings()).containsEntry(10L, nodeId);

        binding.remove(10L);
        assertThat(binding.findNodeId(10L)).isNull();
    }

    @Test
    @DisplayName("이미 바인딩된 스키마 요소는 다시 바인딩할 수 없고, 바인딩이 없으면 필수 조회에서 예외가 발생한다")
    void rejectsDuplicateBindingAndMissingRequiredBinding() {
        SchemaDiagramBinding binding = new SchemaDiagramBinding();
        binding.bind(10L, DiagramNodeId.of("node-1"));

        assertThatThrownBy(() -> binding.bind(10L, DiagramNodeId.of("node-2")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already bound");
        assertThatThrownBy(() -> binding.requireNodeId(99L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("복원한 바인딩의 매핑 목록은 밖에서 수정할 수 없다")
    void restoreAndMappingsUseDefensiveCopies() {
        DiagramNodeId nodeId = DiagramNodeId.of("node-1");
        SchemaDiagramBinding binding = SchemaDiagramBinding.restore(Map.of(1L, nodeId));

        assertThat(binding.mappings()).containsOnlyKeys(1L);
        assertThatThrownBy(() -> binding.mappings().put(2L, nodeId))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
