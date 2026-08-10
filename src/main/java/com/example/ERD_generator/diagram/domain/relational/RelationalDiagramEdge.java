package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.edge.AbstractDiagramEdge;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalEdgeStyle;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RelationalDiagramEdge
        extends AbstractDiagramEdge<RelationalEdgeStyle> {

    public RelationalDiagramEdge(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            RelationalEdgeStyle style
    ) {
        super(
                id,
                sourceNodeId,
                targetNodeId,
                direction,
                labels,
                style
        );
    }

    void applyStyle(
            RelationalEdgeStyle style
    ) {
        changeStyle(style);
    }
}