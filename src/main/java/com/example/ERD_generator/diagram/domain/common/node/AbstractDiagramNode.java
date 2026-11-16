package com.example.ERD_generator.diagram.domain.common.node;

import com.example.ERD_generator.diagram.domain.common.DiagramNodeType;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.style.NodeStyle;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractDiagramNode<
        T extends DiagramNodeType,
        S extends NodeStyle<?>
        > {

    private DiagramNodeId id;

    private T nodeType;

    private DiagramPosition position;

    private S style;

    protected AbstractDiagramNode(
            DiagramNodeId id,
            T nodeType,
            DiagramPosition position,
            S style
    ) {
        this.id = Objects.requireNonNull(id);
        this.nodeType = Objects.requireNonNull(nodeType);
        this.position = Objects.requireNonNull(position);
        this.style = Objects.requireNonNull(style);
    }

    public abstract String displayName();

    public boolean isIdentifier() {
        return false;
    }

    public final boolean isType(T type) {
        return this.nodeType == Objects.requireNonNull(type);
    }

    public final T getNodeType() {
        return nodeType;
    }

    public final void moveTo(DiagramPosition position) {
        this.position = Objects.requireNonNull(position);
    }

    protected final void changeStyle(S style) {
        this.style = Objects.requireNonNull(style);
    }
}
