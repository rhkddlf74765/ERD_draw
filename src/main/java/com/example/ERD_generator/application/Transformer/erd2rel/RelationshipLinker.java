package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;

import java.util.List;
import java.util.Map;

public class RelationshipLinker {

    public void link(List<KeySpec> keySpecs, Map<String, SchemaTable> tableRegistry) {
        for (KeySpec keySpec : keySpecs) {
            // identify dominant and subor
            List<SchemaTable> dominants = identifyDominants(keySpec.dominantTableName(), tableRegistry);
            SchemaTable subordinate = identifySubordinate(keySpec.subordinateTableName(), tableRegistry);
            SchemaColumn fkColumn = createFkColumn(dominants, subordinate);
            addFkConstraint(fkColumn, keySpec.keySpecConstraint());
            adjustPolicy(subordinateTable, fkColumn, keySpec.keyIdentifyingPolicy());
        }
    }

}
