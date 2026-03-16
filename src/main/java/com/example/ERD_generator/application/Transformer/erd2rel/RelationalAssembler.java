package com.example.ERD_generator.application.Transformer.erd2rel;


import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RelationalAssembler implements Assembler<RelationalMappingBlueprint, RelationalMappingResult, RelationalMappingContext> {

    private RelationshipLinker relationshipLinker;

    @Override
    public RelationalMappingResult assemble(RelationalMappingBlueprint input, RelationalMappingContext context) {

        Long userId = input.getUserId();

        List<SchemaTable> newTables = new ArrayList<>();
        List<SchemaTable> junctionTables = new ArrayList<>();

        Map<String, SchemaTable> tableRegistry = new HashMap<>();

        for (SchemaTableSpec tableSpec : input.getTableSpecs()) {
            String tableName = tableSpec.tableName();

            SchemaTable newTable = context.contains(tableName)
                    ? context.findTableByName(tableName).orElse(null)
                    : new SchemaTable(tableName, userId);

            if (newTable == null) {
                throw new IllegalArgumentException("Table not found");
            }

            tableRegistry.put(tableName, newTable);
        }

        // create new table (GENERAL / JUNCTION)
        input.getTableSpecs()
                .forEach(
                        tableSpec -> {
                            if (tableSpec.origin() == SchemaTableSpec.TableOrigin.GENERAL){
                                newTables.add(new SchemaTable(tableSpec.tableName(), input.getUserId()));
                            }
                            else {
                                junctionTables.add(new SchemaTable(tableSpec.tableName(), input.getUserId()));
                            }
                        }
                );


        // add column into the table
        input.getColumnSpecs().forEach(colSpec -> {
            SchemaColumn col = colSpec.column();
            String tableName = colSpec.ownerTableName();
        });

        if (input.getKeySpec() != null) {
            relationshipLinker.link();
        }

    }


}
