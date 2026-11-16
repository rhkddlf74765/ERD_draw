package com.example.ERD_generator.diagram.domain.relational.change;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;

import java.util.Objects;

public record RelationalNodeStyleChange(
        DiagramNodeId nodeId,
        DiagramNodeStyleView style
) {

    public RelationalNodeStyleChange {
        Objects.requireNonNull(nodeId);
        Objects.requireNonNull(style);
    }
}
