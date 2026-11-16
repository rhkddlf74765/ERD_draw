package com.example.ERD_generator.diagram.domain.common.edge;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.style.EdgeStyle;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractDiagramEdge<S extends EdgeStyle> {

    private DiagramEdgeId id;

    private DiagramNodeId sourceNodeId;
    private DiagramNodeId targetNodeId;

    private EdgeDirection direction;

    private EdgeLabels labels;

    private S style;

    protected AbstractDiagramEdge(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            S style
    ) {
        this.id = Objects.requireNonNull(id);
        this.sourceNodeId =
                Objects.requireNonNull(sourceNodeId);
        this.targetNodeId =
                Objects.requireNonNull(targetNodeId);

        this.direction =
                Objects.requireNonNull(direction);

        this.labels =
                Objects.requireNonNull(labels);

        this.style =
                Objects.requireNonNull(style);
    }

    public final boolean connects(
            DiagramNodeId nodeId
    ) {
        Objects.requireNonNull(nodeId);

        return sourceNodeId.equals(nodeId)
                || targetNodeId.equals(nodeId);
    }

    public final boolean connects(
            DiagramNodeId first,
            DiagramNodeId second
    ) {
        Objects.requireNonNull(first);
        Objects.requireNonNull(second);

        return (
                sourceNodeId.equals(first)
                        && targetNodeId.equals(second)
        ) || (
                sourceNodeId.equals(second)
                        && targetNodeId.equals(first)
        );
    }

    public final void changeDirection(
            EdgeDirection direction
    ) {
        this.direction =
                Objects.requireNonNull(direction);
    }

    public final void changeLabels(
            EdgeLabels labels
    ) {
        this.labels =
                Objects.requireNonNull(labels);
    }

    protected final void changeStyle(S style) {
        this.style =
                Objects.requireNonNull(style);
    }

    public DiagramEdgeEndpoint sourceEndpoint() {
        return DiagramEdgeEndpoint.empty();
    }

    public DiagramEdgeEndpoint targetEndpoint() {
        return DiagramEdgeEndpoint.empty();
    }

}
