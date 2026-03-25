package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
public class RelationalMappingResult {

    private Long userId;

    private List<SchemaTable> createdTables;

    public RelationalMappingResult(Long userId, ArrayList<SchemaTable> createdTables) {
        this.userId = userId;
        this.createdTables = createdTables;
    }
}
