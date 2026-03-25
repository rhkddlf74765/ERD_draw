package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalAssembler;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;

import java.util.Map;
import java.util.Optional;

/**
 * {@link RelationalAssembler}에 필요한 외부 재료들을 담고 있는 컨텍스트 객체
 * @param externalTables
 */
public record RelationalMappingContext(

        Map<String, SchemaTable> externalTables

){
    public RelationalMappingContext {
        externalTables = Map.copyOf(externalTables);
    }

    public Optional<SchemaTable> findTableByName(String name) {
        return Optional.ofNullable(externalTables.get(name));
    }

    public boolean contains(String name) {
        return externalTables.containsKey(name);
    }

}
