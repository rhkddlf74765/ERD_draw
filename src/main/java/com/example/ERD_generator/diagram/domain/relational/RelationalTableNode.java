package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.node.AbstractDiagramNode;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RelationalTableNode
        extends AbstractDiagramNode<RelationalNodeType, RelationalTableStyle> {

    private String tableName;

    private List<RelationalColumnItem> columns =
            new ArrayList<>();

    public RelationalTableNode(
            DiagramNodeId id,
            String tableName,
            DiagramPosition position,
            RelationalTableStyle style
    ) {
        super(
                id,
                RelationalNodeType.TABLE,
                position,
                style
        );

        this.tableName = Objects.requireNonNull(tableName);
    }

    public void rename(String tableName) {
        this.tableName = Objects.requireNonNull(tableName);
    }

    public void addColumn(RelationalColumnItem column) {
        columns.add(Objects.requireNonNull(column));
    }

    public void updateColumn(
            RelationalColumnItem changedColumn
    ) {
        // TODO
    }

    public void removeColumn(Long columnSchemaId) {
        columns.removeIf(column ->
                Objects.equals(
                        column.schemaId(),
                        columnSchemaId
                )
        );
    }

    void applyStyle(
            RelationalTableStyle style
    ) {
        changeStyle(style);
    }

    @Override
    public String displayName() {
        return tableName;
    }
}