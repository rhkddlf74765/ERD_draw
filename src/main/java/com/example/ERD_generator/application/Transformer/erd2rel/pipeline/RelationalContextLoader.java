package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingContext;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RelationalContextLoader {

    private final SchemaTableRepository schemaTableRepository;

    /**
     * {@link RelationalMappingBlueprint}를 분석하여 조립에 필요한 외부 테이블들을 로드하고
     * {@link RelationalMappingContext}로 포장하여 반환한다.
     * @param blueprint
     * @return
     */
    public RelationalMappingContext load(RelationalMappingBlueprint blueprint, long workspaceId) {

        // 새로 생성될 테이블 이름
        Set<String> createdTableNames = blueprint.getTableSpecs().stream()
                .map(SchemaTableSpec::tableName)
                .collect(Collectors.toSet());

        // 외부에서 로드해야 할 테이블들의 이름 수집
        Set<String> requiredExternalNames = new HashSet<>();

        // ColumnSpec에서 추출
        // column의 부모 테이블 이름 추출
        blueprint.getColumnSpecs().forEach(cs -> {
            // 아직 생성되지 않은 테이블은 로드 대상에서 제외
            if (!createdTableNames.contains(cs.ownerTableName())) {
                requiredExternalNames.add(cs.ownerTableName());
            }
        });

        // KeySpec에서 추출
        blueprint.getKeySpec().forEach(spec -> {
            spec.dominantTableName().forEach(name -> {
                if (!createdTableNames.contains(name)) {
                    requiredExternalNames.add(name);
                }
            });
            String subordinateName = spec.subordinateTableName();
            if (!createdTableNames.contains(subordinateName)) {
                requiredExternalNames.add(subordinateName);
            }
        });

        if (requiredExternalNames.isEmpty()) {
            return new RelationalMappingContext(new HashMap<>());
        }

        Map<String, SchemaTable> loadedTables = schemaTableRepository
                .findByTableNameAndWorkspaceIdIn(requiredExternalNames, workspaceId)
                .stream()
                .collect(Collectors.toMap(SchemaTable::getTableName, table -> table));

        // 필수 테이블이 DB에 없을 경우 예외 발생
        validateExternalTables(requiredExternalNames, loadedTables);

        return new RelationalMappingContext(loadedTables);
    }

    /**
     * 매핑에 필요한 외부 테이블이 모두 불러와졌는지 확인한다.
     *
     * @param required 필요한 테이블 이름
     * @param loaded   저장소에서 찾은 테이블 (이름 → 테이블)
     * @throws EntityNotFoundException 찾지 못한 테이블이 있는 경우
     */
    private void validateExternalTables(Set<String> required, Map<String, SchemaTable> loaded) {
        if (required.size() != loaded.size()) {
            Set<String> missing = new HashSet<>(required);
            missing.removeAll(loaded.keySet());
            throw new EntityNotFoundException("Required tables were not found: " + missing);
        }
    }

}
