package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class SchemaDiagramBinding {

    private final Map<Long, DiagramNodeId> nodeBindings;

    public SchemaDiagramBinding() {
        this.nodeBindings =
                new HashMap<>();
    }

    private SchemaDiagramBinding(
            Map<Long, DiagramNodeId> bindings
    ) {
        this.nodeBindings =
                new HashMap<>(
                        Objects.requireNonNull(bindings)
                );
    }

    static SchemaDiagramBinding restore(
            Map<Long, DiagramNodeId> bindings
    ) {
        return new SchemaDiagramBinding(bindings);
    }

    Map<Long, DiagramNodeId> mappings() {
        return Map.copyOf(nodeBindings);
    }

    public void bind(
            Long schemaElementId,
            DiagramNodeId nodeId
    ) {
        Objects.requireNonNull(schemaElementId);
        Objects.requireNonNull(nodeId);

        DiagramNodeId existing =
                nodeBindings.putIfAbsent(
                        schemaElementId,
                        nodeId
                );

        if (existing != null) {
            throw new IllegalStateException(
                    "Schema element already bound: "
                            + schemaElementId
            );
        }
    }

    public DiagramNodeId findNodeId(
            Long schemaElementId
    ) {
        return nodeBindings.get(schemaElementId);
    }

    public DiagramNodeId requireNodeId(
            Long schemaElementId
    ) {
        DiagramNodeId nodeId =
                nodeBindings.get(schemaElementId);

        if (nodeId == null) {
            throw new IllegalStateException(
                    "Diagram binding not found: "
                            + schemaElementId
            );
        }

        return nodeId;
    }

    public void remove(Long schemaElementId) {
        nodeBindings.remove(schemaElementId);
    }
}