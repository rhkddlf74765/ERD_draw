package com.example.ERD_generator.application.Transformer.erd2rel.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

@Getter
public class RelationalMappingBlueprint {

    private final List<SchemaTableSpec> tableSpecs = new ArrayList<>();
    private final List<SchemaColumnSpec> columnSpecs = new ArrayList<>();
    private final List<KeySpec> keySpec = new ArrayList<>();
    private final List<TableConstraintSpec> tableConstraintSpecs = new ArrayList<>();
    private final Long workspaceId;

    public RelationalMappingBlueprint(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public void addTableConstraintSpec(TableConstraintSpec spec) {
        tableConstraintSpecs.add(spec);
    }

    public void addTableSpec(SchemaTableSpec tableSpec) {
        this.tableSpecs.add(tableSpec);
    }

    public void addColumnSpec(SchemaColumnSpec columnSpec) {
        this.columnSpecs.add(columnSpec);
    }

    public void addKeySpec(KeySpec keySpec) {
        this.keySpec.add(keySpec);
    }

    public void addAll(RelationalMappingBlueprint other) {
        if (!workspaceId.equals(other.workspaceId)) {
            throw new IllegalArgumentException("workspaceId does not match");
        }
        this.tableSpecs.addAll(other.tableSpecs);
        this.columnSpecs.addAll(other.columnSpecs);
        this.keySpec.addAll(other.keySpec);
        this.tableConstraintSpecs.addAll(other.tableConstraintSpecs);
    }
}
