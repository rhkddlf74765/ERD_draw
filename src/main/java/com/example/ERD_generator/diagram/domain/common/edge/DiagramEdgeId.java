package com.example.ERD_generator.diagram.domain.common.edge;

import java.util.UUID;

public record DiagramEdgeId(String value) {

    public DiagramEdgeId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "DiagramEdgeId must not be blank."
            );
        }
    }

    public static DiagramEdgeId of(String value) {
        return new DiagramEdgeId(value);
    }

    public static DiagramEdgeId generate() {
        return new DiagramEdgeId(
                UUID.randomUUID().toString()
        );
    }

    @Override
    public String toString() {
        return value;
    }
}
