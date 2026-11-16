package com.example.ERD_generator.diagram.adapter.out.persistence.mapper;

import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.EdgeLabelsDocument;
import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.ErDiagramEdgeDocument;
import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.ErdEdgeStyleDocument;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.style.EdgeLineType;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramEdge;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramRestoreState;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ErdEdgeDocumentMapper {

    public ErDiagramEdgeDocument toDocument(ErDiagramEdge edge) {
        Objects.requireNonNull(edge);

        return new ErDiagramEdgeDocument(
                edge.getId().value(),
                edge.getSourceNodeId().value(),
                edge.getTargetNodeId().value(),
                edge.getDirection().name(),
                new EdgeLabelsDocument(
                        edge.getLabels().source(),
                        edge.getLabels().middle(),
                        edge.getLabels().target()
                ),
                new ErdEdgeStyleDocument(
                        edge.getStyle().lineType().name(),
                        edge.getStyle().color(),
                        edge.getStyle().width()
                )
        );
    }

    public ErDiagramRestoreState.EdgeState toRestoreState(
            ErDiagramEdgeDocument document
    ) {
        Objects.requireNonNull(document);

        return new ErDiagramRestoreState.EdgeState(
                DiagramEdgeId.of(
                        document.id()
                ),
                DiagramNodeId.of(
                        document.sourceNodeId()
                ),
                DiagramNodeId.of(
                        document.targetNodeId()
                ),
                EdgeDirection.valueOf(
                        document.direction()
                ),
                new EdgeLabels(
                        document.labels().source(),
                        document.labels().middle(),
                        document.labels().target()
                ),
                new ErdEdgeStyle(
                        EdgeLineType.valueOf(
                                document.style().lineType()
                        ),
                        document.style().color(),
                        document.style().width()
                ),
                DiagramEdgeEndpoint.empty(),
                DiagramEdgeEndpoint.empty()
        );
    }

}
