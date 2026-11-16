package com.example.ERD_generator.diagram.domain.common.edge;

import java.util.Objects;

public record DiagramEdgeEndpoint(
        String cardinality,
        String participation
) {

    public static DiagramEdgeEndpoint empty() {
        return new DiagramEdgeEndpoint(null, null);
    }

    public static DiagramEdgeEndpoint of(
            String cardinality,
            String participation
    ) {
        Objects.requireNonNull(cardinality);
        Objects.requireNonNull(participation);

        return new DiagramEdgeEndpoint(
                cardinality,
                participation
        );
    }

    public boolean isEmpty() {
        return cardinality == null
                && participation == null;
    }
}
