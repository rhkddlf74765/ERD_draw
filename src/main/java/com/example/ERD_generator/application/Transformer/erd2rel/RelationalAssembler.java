package com.example.ERD_generator.application.Transformer.erd2rel;


import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RelationalAssembler implements Assembler<RelationalMappingBlueprint, RelationalMappingResult, RelationalMappingContext> {

    private RelationshipLinker relationshipLinker;
    private RelationalService relationalService;

    @Override
    @Transactional
    public RelationalMappingResult assemble(RelationalMappingBlueprint input, RelationalMappingContext context) {

        Long userId = input.getUserId();

        // 가변 Registry 생성
        Map<String, SchemaTable> tableRegistry = new HashMap<>(context.externalTables());

        // tableSpec을 참고하여 테이블 객체 생성
        for (SchemaTableSpec tableSpec : input.getTableSpecs()) {

            String tableName = tableSpec.tableName();

            // 테이블이 존재하지 않는 경우에만 새로 생성
            if (!tableRegistry.containsKey(tableName)) {
                SchemaTable newTable = relationalService.createTable(tableName);
                tableRegistry.put(tableName, newTable);
            }

        }

        // 테이블에 컬럼 추가
        input.getColumnSpecs().forEach(colSpec -> {
            String tableName = colSpec.ownerTableName();
            SchemaTable ownerTable = tableRegistry.get(tableName);

            if (ownerTable == null) {
                throw new IllegalStateException("컬럼을 추가할 테이블이 존재하지 않음: "+tableName);
            }

            relationalService.addColumnToTable(ownerTable, colSpec.column());
        });

        // 관계 연결
        input.getKeySpec().forEach(keySpec -> {
            SchemaTable subordinate = tableRegistry.get(keySpec.subordinateTableName());
            List<SchemaTable> doms = keySpec.dominantTableName().stream()
                            .map(tableRegistry::get)
                            .toList();
            relationshipLinker.link(subordinate, doms, keySpec);
        });

        return new RelationalMappingResult(userId, new ArrayList<>(tableRegistry.values()));
    }


}
