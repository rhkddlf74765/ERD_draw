package com.example.ERD_generator.relationalModel.service;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.FlagConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
import com.example.ERD_generator.relationalModel.repository.SchemaColumnRepository;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RelationalService {
    int iterCount = 0;
    private final SchemaColumnRepository columnRepository;
    private final SchemaTableRepository tableRepository;

    public RelationalService(SchemaColumnRepository schemaColumnRepository, SchemaTableRepository schemaTableRepository) {
        this.columnRepository = schemaColumnRepository;
        this.tableRepository = schemaTableRepository;
    }

    @Transactional
    public void createTable(String tableName) {

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable schemaTable = new SchemaTable(tableName, userId);

        tableRepository.save(schemaTable);
    }

    @Transactional
    public void deleteTable(Long tableId){

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable schemaTable = getTable(tableId);

        tableRepository.delete(schemaTable);
    }

    public SchemaColumn createColumn(String columnName, AttributeType type) {
        return new SchemaColumn(columnName, type);
    }

    @Transactional
    public void deleteColumnFromTable(Long tableId, Long columnId) {

        // find user id
        Long userId = SecurityUtil.getCurrentUserId();

        // find owner table
        SchemaTable owner = getTable(tableId);

        // remove column from owner table
        owner.removeColumn(columnId);
    }

    @Transactional
    public void addColumnToTable(Long tableId, SchemaColumn schemaColumn) {

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable owner = getTable(tableId);

        owner.addColumn(schemaColumn);
    }

    public SchemaTable getTable(Long tableId){

        Long userId = SecurityUtil.getCurrentUserId();

        return tableRepository.findByIdAndUserIdWithColumns(tableId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Table not found"));
    }


    public void relationshipMapping(List<Long> dominantsId, Long subordinateId, RelationMappingType type, boolean needNotNull) {
        // dominant에 해당되는 테이블이 가지는 모든 pk들을 가져와서 그것들을 가리키는 fk를 생성한 후
        // subordinate 테이블에 fk로 추가한다.
        SchemaTable subordinateTable = getTable(subordinateId);

        for (Long dominantId : dominantsId) {

            SchemaTable dominantTable = getTable(dominantId);

            List<Long> pks = dominantTable.getPrimaryKeys();

            for (Long pkId : pks) {
                boolean needUnique = type == RelationMappingType.ONE_TO_ONE;
                SchemaColumn fkColumn = createFk(dominantId, pkId, needUnique, needNotNull);

                if (type.isNeedsJuctionTable()) {
                    fkColumn.addConstraint(ConstraintFactory.createConstraint(ConstraintType.PRIMARY_KEY, null));
                }
                subordinateTable.addColumn(fkColumn);
            }
        }
    }
    public void removeRelationship(List<Long> parentIds, Long fkTableId, RelationMappingType type) {
        for (Long parentId : parentIds) {

            SchemaTable fkSchemaTable = getTable(fkTableId);
            // 테이블에서 fk인 컬럼 삭제
            List<Long> toRemoveColIds = fkSchemaTable.getSchemaColumns().stream()
                    .filter(col -> {
                        Constraint fkCon = col.getConstraint(ConstraintType.FOREIGN_KEY);
                        return fkCon instanceof ForeignKeyConstraint &&
                                ((ForeignKeyConstraint) fkCon).getReferenceEntityId().equals(parentId);
                    })
                    .map(SchemaColumn::getId)
                    .toList();

            toRemoveColIds.forEach(colId -> deleteColumnFromTable(fkTableId,colId));
        }
    }

    @Transactional
    public void addConstraintToColumn(Constraint constraint, SchemaColumn schemaColumn) {
        schemaColumn.addConstraint(constraint);
    }

    @Transactional
    public void deleteConstraintFromColumn(ConstraintType type, SchemaColumn schemaColumn){
        schemaColumn.deleteConstraint(type);
    }

    public SchemaTable createJunctionTable(String name) {

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable junctionSchemaTable = new SchemaTable(name, userId);

        return tableRepository.save(junctionSchemaTable);
    }

    @Transactional
    public SchemaColumn createFk(Long tableId, Long dominantPKId, boolean needUnique, boolean needNotNull) {
        // 외래키 컬럼 객체 생성 및 반환
        SchemaTable dominantSchemaTable = getTable(tableId);

        SchemaColumn dominantPK = dominantSchemaTable.getColumn(dominantPKId);

        String fkName = fkNameCreator(dominantSchemaTable, dominantPK);

        SchemaColumn fk = new SchemaColumn(fkName, dominantPK.getType());
        Constraint con = ConstraintFactory.createConstraint(ConstraintType.FOREIGN_KEY, List.of(tableId.toString(), dominantPKId.toString()));
        addConstraintToColumn(con, fk);

        if (needUnique) {
            con = ConstraintFactory.createConstraint(ConstraintType.UNIQUE_KEY, null);
            addConstraintToColumn(con, fk);
        }
        if (needNotNull) {
            con = ConstraintFactory.createConstraint(ConstraintType.NOT_NULL, null);
            addConstraintToColumn(con, fk);
        }
        return fk;
    }

    public String fkNameCreator(SchemaTable dominantSchemaTable, SchemaColumn dominantPK) {
        String result = dominantSchemaTable.getTableName().substring(0, 1).toUpperCase();
        for (int i = 0; i < iterCount; i++) {
            result += dominantSchemaTable.getTableName().substring(0, 1).toUpperCase();
        }
        System.out.println(iterCount);
        iterCount++;
        return result + dominantPK.getName();
    }

    public List<Long> getTablesPksId(Long tableId){
        SchemaTable t = getTable(tableId);
        return t.getPrimaryKeys();
    }

}
