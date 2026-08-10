package com.example.ERD_generator.diagram.domain.common.edge;

public enum EdgeDirection {

    UNDIRECTED,
    SOURCE_TO_TARGET,
    TARGET_TO_SOURCE,
    BIDIRECTIONAL;

    public boolean hasSourceArrow() {
        return this == TARGET_TO_SOURCE
                || this == BIDIRECTIONAL;
    }

    public boolean hasTargetArrow() {
        return this == SOURCE_TO_TARGET
                || this == BIDIRECTIONAL;
    }

}
