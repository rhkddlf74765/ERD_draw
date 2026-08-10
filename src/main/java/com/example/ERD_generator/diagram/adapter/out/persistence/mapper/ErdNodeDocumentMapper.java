package com.example.ERD_generator.diagram.adapter.out.persistence.mapper;

import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.ErDiagramNodeDocument;
import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.ErdNodeStyleDocument;
import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.PositionDocument;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramNode;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramRestoreState;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ErdNodeDocumentMapper {

    public ErDiagramNodeDocument toDocument(ErDiagramNode node) {
        Objects.requireNonNull(node);

        return new ErDiagramNodeDocument(
                node.getId().value(),
                node.getNodeType().name(),
                node.getLabel(),
                new PositionDocument(
                        node.getPosition().x(),
                        node.getPosition().y()
                ),
                toDocument(
                        node.getStyle()
                )
        );
    }

    public ErDiagramRestoreState.NodeState toRestoreState(
            ErDiagramNodeDocument document
    ) {
        Objects.requireNonNull(document);

        return new ErDiagramRestoreState.NodeState(
                DiagramNodeId.of(
                        document.id()
                ),
                ErdNodeType.valueOf(
                        document.nodeType()
                ),
                document.label(),
                new DiagramPosition(
                        document.position().x(),
                        document.position().y()
                ),
                toDomainStyle(
                        document.style()
                )
        );
    }

    ErdNodeStyleDocument toDocument(
            ErdNodeStyle style
    ) {
        return new ErdNodeStyleDocument(
                style.shape().name(),
                style.fillColor(),
                style.borderColor(),
                style.width(),
                style.height()
        );
    }

    ErdNodeStyle toDomainStyle(
            ErdNodeStyleDocument document
    ) {
        return new ErdNodeStyle(
                ErdNodeShape.valueOf(
                        document.shape()
                ),
                document.fillColor(),
                document.borderColor(),
                document.width(),
                document.height()
        );
    }

}
