package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record DiagramStructureChanged(
        List<DiagramNodeView> addedNodes,
        List<DiagramNodeView> changedNodes,
        List<String> removedNodeIds,
        List<DiagramEdgeView> connectedEdges,
        List<DiagramEdgeView> changedEdges,
        List<String> disconnectedEdgeIds
) {

    public DiagramStructureChanged {
        addedNodes = List.copyOf(addedNodes);
        changedNodes = List.copyOf(changedNodes);
        removedNodeIds = List.copyOf(removedNodeIds);
        connectedEdges = List.copyOf(connectedEdges);
        changedEdges = List.copyOf(changedEdges);
        disconnectedEdgeIds = List.copyOf(disconnectedEdgeIds);
    }

    public static DiagramStructureChanged empty() {
        return new DiagramStructureChanged(
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    public static DiagramStructureChanged created(
            List<DiagramNodeView> nodes,
            List<DiagramEdgeView> edges
    ) {
        return new DiagramStructureChanged(
                nodes,
                List.of(),
                List.of(),
                edges,
                List.of(),
                List.of()
        );
    }

    public static DiagramStructureChanged removed(
            List<String> nodeIds,
            List<String> edgeIds
    ) {
        return new DiagramStructureChanged(
                List.of(),
                List.of(),
                nodeIds,
                List.of(),
                List.of(),
                edgeIds
        );
    }

    public static DiagramStructureChanged changed(
            List<DiagramNodeView> nodes,
            List<DiagramEdgeView> edges
    ) {
        return new DiagramStructureChanged(
                List.of(),
                nodes,
                List.of(),
                List.of(),
                edges,
                List.of()
        );
    }

    public DiagramStructureChanged merge(
            DiagramStructureChanged other
    ) {
        Objects.requireNonNull(other);

        return new DiagramStructureChanged(
                concat(addedNodes, other.addedNodes),
                concat(changedNodes, other.changedNodes),
                concat(removedNodeIds, other.removedNodeIds),
                concat(connectedEdges, other.connectedEdges),
                concat(changedEdges, other.changedEdges),
                concat(disconnectedEdgeIds, other.disconnectedEdgeIds)
        );
    }

    public boolean isEmpty() {
        return addedNodes.isEmpty()
                && changedNodes.isEmpty()
                && removedNodeIds.isEmpty()
                && connectedEdges.isEmpty()
                && changedEdges.isEmpty()
                && disconnectedEdgeIds.isEmpty();
    }

    private static <T> List<T> concat(
            List<T> first,
            List<T> second
    ) {
        List<T> merged =
                new ArrayList<>(first.size() + second.size());

        merged.addAll(first);
        merged.addAll(second);

        return List.copyOf(merged);
    }
}
