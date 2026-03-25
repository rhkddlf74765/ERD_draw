package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class RelationalValidator {

    public void validate(RelationalMappingResult result) {
        List<SchemaTable> createdTables = result.getCreatedTables();

        for (SchemaTable createdTable : createdTables) {
            checkPrimaryKeyExists(createdTable);
            checkColumnNameDuplication(createdTable);
        }

        checkCircularDependencies(createdTables);
    }

    private void checkCircularDependencies(List<SchemaTable> tables) {
    }

    private void checkColumnNameDuplication(SchemaTable table) {
        Set<String> columnNames = new HashSet<>();
        for (SchemaColumn column : table.getColumns()) {
            if (!columnNames.add(column.getName())) {
                throw new IllegalStateException("무결성 위반: 테이블 " + table.getTableName() + "에 중복된 컬럼명 " + column.getName() +
                        "존재");
            }
        }
    }

    private void checkPrimaryKeyExists(SchemaTable table) {

        boolean hasPk = table.getConstraintBundles().stream()
                .anyMatch(tc -> tc.hasType(ConstraintType.PRIMARY_KEY));

        if (!hasPk)
            throw new IllegalStateException("무결성 위반: 테이블 '" + table.getTableName() + "'에 Primary Key가 정의되지 않았습니다.");

    }

}
