package com.example.ERD_generator.diagram.domain.erd.change;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;

import java.util.Objects;

public record ErdNodeStyleChange(
        DiagramNodeId nodeId,
        ErdNodeStyle style
) {

    public ErdNodeStyleChange {
        Objects.requireNonNull(nodeId);
        Objects.requireNonNull(style);
    }

}
