package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class RelationalDraft {

    private final List<SchemaTable> tables = new ArrayList<>();
    private final List<SchemaColumnSpec> columns = new ArrayList<>();
    private final List<KeySpec> keySpec = new ArrayList<>();

    public void addTable(SchemaTable table) {
        this.tables.add(table);
    }

    public void addColumn(SchemaColumnSpec column) {
        this.columns.add(column);
    }

    public void addKeySpec(KeySpec keySpec) {
        this.keySpec.add(keySpec);
    }

    public void addAll(RelationalDraft other) {
        this.tables.addAll(other.tables);
        this.columns.addAll(other.columns);
        this.keySpec.addAll(other.keySpec);
    }

}
