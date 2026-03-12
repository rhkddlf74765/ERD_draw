package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class RelationalMappingResult {

    private final List<SchemaTable> tables = new ArrayList<>();
    private final List<SchemaColumn> columns = new ArrayList<>();

    public void addTable(SchemaTable table) {
        this.tables.add(table);
    }

    public void addColumn(SchemaColumn column) {
        this.columns.add(column);
    }

    public void addAll(RelationalMappingResult other) {
        this.tables.addAll(other.tables);
        this.columns.addAll(other.columns);
    }

}
