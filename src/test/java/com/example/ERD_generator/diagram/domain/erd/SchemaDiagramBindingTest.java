package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchemaDiagramBindingTest {

    @Test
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
    void restoreAndMappingsUseDefensiveCopies() {
        DiagramNodeId nodeId = DiagramNodeId.of("node-1");
        SchemaDiagramBinding binding = SchemaDiagramBinding.restore(Map.of(1L, nodeId));

        assertThat(binding.mappings()).containsOnlyKeys(1L);
        assertThatThrownBy(() -> binding.mappings().put(2L, nodeId))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
