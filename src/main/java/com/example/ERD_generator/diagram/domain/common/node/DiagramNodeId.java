package com.example.ERD_generator.diagram.domain.common.node;

import java.util.UUID;

public record DiagramNodeId(String value) {

    public DiagramNodeId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "DiagramNodeId must not be blank."
            );
        }
    }

    public static DiagramNodeId of(String value) {
        return new DiagramNodeId(value);
    }

    public static DiagramNodeId generate() {
        return new DiagramNodeId(
                UUID.randomUUID().toString()
        );
    }

    @Override
    public String toString() {
        return value;
    }
}
