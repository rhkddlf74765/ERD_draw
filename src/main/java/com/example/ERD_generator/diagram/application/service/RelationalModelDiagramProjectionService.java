package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramColumnRow;
import com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramForeignKeyRow;
import com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramProjectionQueryRepository;
import com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramTableRow;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.RelationalColumnItem;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagram;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagramEdge;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagramFactory;
import com.example.ERD_generator.diagram.domain.relational.RelationalNodeType;
import com.example.ERD_generator.diagram.domain.relational.RelationalTableNode;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalEdgeStyle;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalModelDiagramProjectionService {

    private static final double NODE_WIDTH = 220.0;
    private static final double NODE_HEIGHT = 140.0;
    private static final double HORIZONTAL_GAP = 280.0;
    private static final double VERTICAL_GAP = 210.0;
    private static final int COLUMNS_PER_ROW = 3;

    private final RelationalDiagramProjectionQueryRepository projectionQueryRepository;
    private final RelationalDiagramFactory relationalDiagramFactory;

    @Transactional(readOnly = true)
    public RelationalDiagram project(Long workspaceId) {
        List<RelationalDiagramTableRow> tables =
                projectionQueryRepository.findTables(workspaceId);

        Map<Long, List<RelationalDiagramColumnRow>> columnsByTableId =
                projectionQueryRepository.findColumns(workspaceId)
                        .stream()
                        .collect(Collectors.groupingBy(
                                RelationalDiagramColumnRow::tableId
                        ));

        RelationalDiagram diagram = relationalDiagramFactory.create(workspaceId);

        for (int index = 0; index < tables.size(); index++) {
            RelationalDiagramTableRow table = tables.get(index);
            diagram.addTable(toNode(
                    table,
                    columnsByTableId.getOrDefault(table.tableId(), List.of()),
                    index
            ));
        }

        for (RelationalDiagramForeignKeyRow foreignKey :
                projectionQueryRepository.findForeignKeys(workspaceId)) {
            diagram.addForeignKey(toEdge(foreignKey));
        }

        return diagram;
    }

    private RelationalTableNode toNode(
            RelationalDiagramTableRow table,
            List<RelationalDiagramColumnRow> columns,
            int index
    ) {
        int row = index / COLUMNS_PER_ROW;
        int layoutColumn = index % COLUMNS_PER_ROW;

        RelationalTableNode node = new RelationalTableNode(
                DiagramNodeId.of(nodeId(table)),
                table.tableName(),
                new DiagramPosition(
                        layoutColumn * HORIZONTAL_GAP,
                        row * VERTICAL_GAP
                ),
                new RelationalTableStyle(
                        com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeShape.TABLE,
                        "#EAEAEA",
                        "#111111",
                        "#FFFFFF",
                        "#222222",
                        "#555555",
                        NODE_WIDTH,
                        40.0,
                        Math.max(24.0, (NODE_HEIGHT - 40.0) / 3.0)
                )
        );

        columns.stream()
                .map(this::toColumnItem)
                .forEach(node::addColumn);

        return node;
    }

    private RelationalColumnItem toColumnItem(RelationalDiagramColumnRow column) {
        return new RelationalColumnItem(
                column.columnId(),
                column.columnName(),
                column.dataType().name(),
                column.primaryKey(),
                column.foreignKey(),
                column.nullable()
        );
    }

    private RelationalDiagramEdge toEdge(RelationalDiagramForeignKeyRow foreignKey) {
        return new RelationalDiagramEdge(
                DiagramEdgeId.of(edgeId(foreignKey)),
                DiagramNodeId.of(nodeId(foreignKey.ownerTableId())),
                DiagramNodeId.of(nodeId(foreignKey.referencedTableId())),
                EdgeDirection.SOURCE_TO_TARGET,
                new EdgeLabels(null, foreignKey.groupName(), null),
                RelationalEdgeStyle.defaultStyle()
        );
    }

    private String nodeId(RelationalDiagramTableRow table) {
        return nodeId(table.tableId());
    }

    private String nodeId(Long tableId) {
        return "rel-table-" + tableId;
    }

    private String edgeId(RelationalDiagramForeignKeyRow foreignKey) {
        return "rel-fk-" + foreignKey.ownerTableId()
                + "-"
                + foreignKey.referencedTableId()
                + "-"
                + foreignKey.groupName();
    }
}
