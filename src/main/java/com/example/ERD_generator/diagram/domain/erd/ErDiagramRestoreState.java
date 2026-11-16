package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ErDiagramRestoreState(
        Long id,
        Long workspaceId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<NodeState> nodes,
        List<EdgeState> edges,
        Map<Long, DiagramNodeId> bindings,
        Map<ErdNodeType, ErdNodeStyle> customStyles
) {

    public ErDiagramRestoreState {
        Objects.requireNonNull(id);
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(createdAt);
        Objects.requireNonNull(updatedAt);
        Objects.requireNonNull(nodes);
        Objects.requireNonNull(edges);
        Objects.requireNonNull(bindings);
        Objects.requireNonNull(customStyles);

        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
        bindings = Map.copyOf(bindings);
        customStyles = Map.copyOf(customStyles);
    }

    public record NodeState(
            DiagramNodeId id,
            ErdNodeType nodeType,
            String label,
            DiagramPosition position,
            ErdNodeStyle style,
            boolean identifier
    ) {
        public NodeState(
                DiagramNodeId id,
                ErdNodeType nodeType,
                String label,
                DiagramPosition position,
                ErdNodeStyle style
        ) {
            this(
                    id,
                    nodeType,
                    label,
                    position,
                    style,
                    false
            );
        }
    }

    public record EdgeState(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            ErdEdgeStyle style,
            DiagramEdgeEndpoint sourceEndpoint,
            DiagramEdgeEndpoint targetEndpoint
    ) {
        public EdgeState(
                DiagramEdgeId id,
                DiagramNodeId sourceNodeId,
                DiagramNodeId targetNodeId,
                EdgeDirection direction,
                EdgeLabels labels,
                ErdEdgeStyle style
        ) {
            this(
                    id,
                    sourceNodeId,
                    targetNodeId,
                    direction,
                    labels,
                    style,
                    DiagramEdgeEndpoint.empty(),
                    DiagramEdgeEndpoint.empty()
            );
        }
    }
}
