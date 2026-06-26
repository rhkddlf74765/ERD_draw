package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.DefaultConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.diagram.domain.*;
import com.example.ERD_generator.diagram.repository.RelationalDiagramRepository;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalDiagramService {

    private final WorkSpaceRepository workSpaceRepository;
    private final RelationalDiagramRepository relationalDiagramRepository;

    @Transactional
    public DiagramData buildAndStore(Long workspaceId, List<SchemaTable> tables) {
        List<SchemaTable> safeTables = tables == null ? List.of() : List.copyOf(tables);
        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();
        Map<Long, String> tableNamesById = safeTables.stream()
                .filter(table -> table.getId() != null)
                .collect(Collectors.toMap(SchemaTable::getId, SchemaTable::getTableName, (left, right) -> left, HashMap::new));
        Map<Long, String> nodeIdsByTableId = new HashMap<>();
        double currentRowY = 40.0;
        double currentRowMaxHeight = 0.0;

        for (int index = 0; index < safeTables.size(); index++) {
            if (index > 0 && index % 2 == 0) {
                currentRowY += currentRowMaxHeight + 60.0;
                currentRowMaxHeight = 0.0;
            }

            SchemaTable table = safeTables.get(index);
            List<DiagramField> fields = table.getColumns().stream()
                    .sorted(Comparator.comparing(SchemaColumn::getName))
                    .map(column -> toDiagramField(column, tableNamesById))
                    .toList();

            double height = 78.0 + Math.max(fields.size(), 1) * 28.0;
            currentRowMaxHeight = Math.max(currentRowMaxHeight, height);
            DiagramNode node = new DiagramNode(
                    "table-" + table.getId(),
                    table.getTableName(),
                    DiagramNodeType.ENTITY,
                    DiagramShape.RECTANGLE,
                    false,
                    false,
                    40.0 + (index % 2) * 480.0,
                    currentRowY,
                    420.0,
                    height,
                    List.of(),
                    fields
            );
            nodes.add(node);
            if (table.getId() != null) {
                nodeIdsByTableId.put(table.getId(), node.getId());
            }
        }

        for (SchemaTable table : safeTables) {
            edges.addAll(toForeignKeyEdges(table, nodeIdsByTableId));
        }

        DiagramData diagramData = new DiagramData(nodes, edges);
        store(workspaceId, diagramData);
        return diagramData;
    }

    @Transactional(readOnly = true)
    public DiagramData readStoredDiagram(Long workspaceId) {
        DiagramData diagramData = loadRelationalDiagram(workspaceId).getDiagramData();
        return diagramData == null ? DiagramData.empty() : diagramData;
    }

    @Transactional
    public void createNode(Long workspaceId, DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement relational diagram node creation");
    }

    @Transactional
    public void updateNode(Long workspaceId, String nodeId, DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement relational diagram node update");
    }

    @Transactional
    public void deleteNode(Long workspaceId, String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement relational diagram node deletion");
    }

    private void store(Long workspaceId, DiagramData diagramData) {
        loadRelationalDiagram(workspaceId).setDiagramData(diagramData == null ? DiagramData.empty() : diagramData);
    }

    private RelationalDiagram loadRelationalDiagram(Long workspaceId) {
        assertWorkspaceExists(workspaceId);
        return relationalDiagramRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> relationalDiagramRepository.save(RelationalDiagram.create(workspaceId)));
    }

    private void assertWorkspaceExists(Long workspaceId) {
        if (!workSpaceRepository.existsById(workspaceId)) {
            throw new IllegalArgumentException("workspace not found");
        }
    }

    private DiagramField toDiagramField(SchemaColumn column, Map<Long, String> tableNamesById) {
        return new DiagramField(
                column.getName(),
                column.getType() == null ? "" : column.getType().name(),
                formatConstraints(column.getConstraints(), tableNamesById)
        );
    }

    private List<DiagramEdge> toForeignKeyEdges(SchemaTable table, Map<Long, String> nodeIdsByTableId) {
        if (table == null || table.getId() == null) {
            return List.of();
        }

        String fromNodeId = nodeIdsByTableId.get(table.getId());
        if (fromNodeId == null) {
            return List.of();
        }

        List<DiagramEdge> edges = new ArrayList<>();
        for (ForeignKeyColumnGroup group : table.getForeignKeyColumnGroups()) {
            if (group == null || group.getReferencedTable() == null || group.getReferencedTable().getId() == null) {
                continue;
            }

            String toNodeId = nodeIdsByTableId.get(group.getReferencedTable().getId());
            if (toNodeId == null) {
                continue;
            }

            for (ForeignKeyColumnMember member : group.getMembers()) {
                if (member == null || member.getLocalColumn() == null || member.getReferencedColumn() == null) {
                    continue;
                }
                if (!isPrimaryKeyReference(group.getReferencedTable(), member.getReferencedColumn())) {
                    continue;
                }

                edges.add(new DiagramEdge(
                        fromNodeId,
                        toNodeId,
                        member.getLocalColumn().getName(),
                        member.getReferencedColumn().getName(),
                        "FK-PK",
                        "FOREIGN_KEY_REFERENCE"
                ));
            }
        }

        return edges;
    }

    private boolean isPrimaryKeyReference(SchemaTable referencedTable, SchemaColumn referencedColumn) {
        return referencedTable.getPrimaryKeys().stream()
                .anyMatch(primaryKey -> Objects.equals(primaryKey.getId(), referencedColumn.getId()));
    }

    private String formatConstraints(List<Constraint> constraints, Map<Long, String> tableNamesById) {
        if (constraints == null || constraints.isEmpty()) {
            return "-";
        }

        return constraints.stream()
                .map(constraint -> formatConstraint(constraint, tableNamesById))
                .filter(value -> !value.isBlank())
                .collect(Collectors.joining(", "));
    }

    private String formatConstraint(Constraint constraint, Map<Long, String> tableNamesById) {
        if (constraint == null || constraint.getType() == null) {
            return "";
        }

        return switch (constraint.getType()) {
            case DEFAULT -> formatDefaultConstraint(constraint);
            case FOREIGN_KEY -> formatForeignKeyConstraint(constraint, tableNamesById);
            case PRIMARY_KEY -> "PK";
            case UNIQUE_KEY -> "UNIQUE";
            case NOT_NULL -> "NOT NULL";
        };
    }

    private String formatDefaultConstraint(Constraint constraint) {
        if (constraint instanceof DefaultConstraint defaultConstraint) {
            return "DEFAULT " + defaultConstraint.getValue();
        }
        return "DEFAULT";
    }

    private String formatForeignKeyConstraint(Constraint constraint, Map<Long, String> tableNamesById) {
        if (constraint instanceof ForeignKeyConstraint foreignKeyConstraint) {
            Long referenceTableId = foreignKeyConstraint.getReferenceTableId();
            String referenceTableName = tableNamesById.get(referenceTableId);
            return referenceTableName == null ? "FK" : "FK->" + referenceTableName;
        }
        return "FK";
    }
}
