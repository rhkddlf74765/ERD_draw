package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
public class RelationalMappingBlueprint {

    private final List<SchemaTableSpec> tableSpecs = new ArrayList<>();
    private final List<SchemaColumnSpec> columnSpecs = new ArrayList<>();
    private final List<KeySpec> keySpec = new ArrayList<>();
    private final List<TableConstraintSpec> tableConstraintSpecs = new ArrayList<>();

    /**
     * 객체가 생성되는 시점에만 딱 한 번 정해지고 절대 바뀌지 않는다.
     */
    private final Long userId;

    public void addTableConstraintSpec(TableConstraintSpec spec) {
        tableConstraintSpecs.add(spec);
    }

    public RelationalMappingBlueprint(Long userId) {
        this.userId = userId;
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
        if (userId != other.userId) {
            throw new IllegalArgumentException("userId does not match");
        }
        this.tableSpecs.addAll(other.tableSpecs);
        this.columnSpecs.addAll(other.columnSpecs);
        this.keySpec.addAll(other.keySpec);
        this.tableConstraintSpecs.addAll(other.tableConstraintSpecs);
    }

}
