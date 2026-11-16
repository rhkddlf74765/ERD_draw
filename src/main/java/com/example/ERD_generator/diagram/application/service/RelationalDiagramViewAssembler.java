package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.relational.RelationalColumnItem;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagram;
import com.example.ERD_generator.diagram.domain.relational.RelationalTableNode;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalColumnItemView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalTableNodeView;
import org.springframework.stereotype.Component;

@Component
public class RelationalDiagramViewAssembler {

    public RelationalDiagramView toView(RelationalDiagram diagram) {
        return new RelationalDiagramView(
                diagram.tableNodes()
                        .stream()
                        .map(this::toNodeView)
                        .toList(),
                diagram.edges()
                        .stream()
                        .map(DiagramEdgeView::from)
                        .toList(),
                DiagramViewportView.DEFAULT
        );
    }

    private RelationalTableNodeView toNodeView(RelationalTableNode node) {
        return new RelationalTableNodeView(
                node.getId().value(),
                node.displayName(),
                node.getPosition().x(),
                node.getPosition().y(),
                node.getNodeType().name(),
                DiagramNodeStyleView.from(node.getStyle()),
                node.getColumns()
                        .stream()
                        .map(this::toColumnView)
                        .toList()
        );
    }

    private RelationalColumnItemView toColumnView(RelationalColumnItem column) {
        return new RelationalColumnItemView(
                column.schemaId(),
                column.name(),
                column.dataType(),
                column.primaryKey(),
                column.foreignKey(),
                column.nullable()
        );
    }
}
