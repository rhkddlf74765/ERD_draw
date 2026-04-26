package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

@Getter
public class RelationalMappingResult {

    private Long workspaceId;
    private List<SchemaTable> createdTables;

    public RelationalMappingResult(Long workspaceId, ArrayList<SchemaTable> createdTables) {
        this.workspaceId = workspaceId;
        this.createdTables = createdTables;
    }
}
