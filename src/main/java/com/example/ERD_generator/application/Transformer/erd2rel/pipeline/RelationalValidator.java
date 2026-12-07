package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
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

    /**
     * 한 테이블 안에 같은 이름의 컬럼이 없는지 확인한다.
     *
     * @param table 확인할 테이블
     * @throws IllegalStateException 같은 이름의 컬럼이 두 개 이상인 경우
     */
    private void checkColumnNameDuplication(SchemaTable table) {
        Set<String> columnNames = new HashSet<>();
        for (SchemaColumn column : table.getColumns()) {
            if (!columnNames.add(column.getName())) {
                throw new IllegalStateException("Integrity violation: table '" + table.getTableName()
                        + "' has duplicate column '" + column.getName() + "'");
            }
        }
    }

    /**
     * 테이블에 기본 키가 있는지 확인한다.
     *
     * @param table 확인할 테이블
     * @throws IllegalStateException 기본 키가 없는 경우
     */
    private void checkPrimaryKeyExists(SchemaTable table) {

        boolean hasPk = table.hasPrimaryKey();

        if (!hasPk)
            throw new IllegalStateException("Integrity violation: table '" + table.getTableName() + "' has no primary key.");

    }

}
