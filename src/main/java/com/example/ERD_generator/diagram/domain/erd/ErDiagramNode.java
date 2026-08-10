package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.node.AbstractDiagramNode;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErDiagramNode
        extends AbstractDiagramNode<ErdNodeType, ErdNodeStyle> {

    private String label;

    ErDiagramNode(
            DiagramNodeId id,
            ErdNodeType nodeType,
            String label,
            DiagramPosition position,
            ErdNodeStyle style
    ) {
        super(
                id,
                nodeType,
                position,
                style
        );

        this.label = Objects.requireNonNull(label);
    }

    public void rename(String label) {
        this.label = Objects.requireNonNull(label);
    }

    void applyStyle(
            ErdNodeStyle style
    ) {
        changeStyle(style);
    }

    @Override
    public String displayName() {
        return label;
    }
}