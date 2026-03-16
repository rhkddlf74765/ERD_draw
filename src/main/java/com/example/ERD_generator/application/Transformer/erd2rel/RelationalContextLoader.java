package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class RelationalContextLoader {

    private final SchemaTableRepository schemaTableRepository;

    /**
     * {@link RelationalMappingBlueprint}를 분석하여 조립에 필요한 외부 테이블들을 로드하고
     * {@link RelationalMappingContext}로 포장하여 반환한다.
     * @param blueprint
     * @return
     */
    public RelationalMappingContext load(RelationalMappingBlueprint blueprint, long userId) {

        // 새로 생성될 테이블 이름
        Set<String> newTableNames = blueprint.getTableSpecs().stream()
                .map(SchemaTableSpec::tableName)
                .collect(Collectors.toSet());

        // 외부에서 가져와야 할 테이블들의 이름
        // ColumnSpec에서 추출
        Set<String> externalTableNames = blueprint.getColumnSpecs().stream()
                .map(SchemaColumnSpec::ownerTableName)
                .collect(Collectors.toSet());

        // KeySpec에서 추출
        blueprint.getKeySpec().forEach(spec -> {
            spec.dominantTableName().forEach(dominantTableName -> {
                if (!newTableNames.contains(dominantTableName)) {
                    externalTableNames.add(dominantTableName);
                }
            });
            String subordinateName = spec.subordinateTableName();
            if (!newTableNames.contains(subordinateName)) {
                newTableNames.add(subordinateName);
            }
        });

        Map<String, SchemaTable> loadedTables = schemaTableRepository
                .findByTableNameAndUserIdIn(externalTableNames, userId)
                .stream()
                .collect(Collectors.toMap(SchemaTable::getTableName, table -> table));

        return new RelationalMappingContext(loadedTables);
    }

}
