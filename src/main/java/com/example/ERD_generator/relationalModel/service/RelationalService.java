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

    /**
     * FK Name 생성기에 사용된다.
     * 나중에 생성 알고리즘을 교체하여 해당 필드를 제거할 예정
     */
    int iterCount = 0;

    private final SchemaTableRepository tableRepository;

    public RelationalService(SchemaColumnRepository schemaColumnRepository, SchemaTableRepository schemaTableRepository) {
        this.tableRepository = schemaTableRepository;
    }

    /**
     * 테이블 이름을 전달받아 테이블 객체를 생성한다.
     * 내부적으로 userId를 가져와서 사용한다.
     * @param tableName: 생성할 테이블 이름
     */
    @Transactional
    public SchemaTable createTable(String tableName) {

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable schemaTable = new SchemaTable(tableName, userId);

        return tableRepository.save(schemaTable);
    }

    /**
     * 테이블 ID를 전달받아서 해당 테이블을 삭제한다.
     * 내부적으로 userId와 tableID를 이용해서 테이블을 찾아낸 후 삭제한다.
     * @param tableId: 테이블 ID
     * @throws IllegalArgumentException {@link #getTable(Long)}: 테이블이 존재하지 않으면 발생
     */
    @Transactional
    public void deleteTable(Long tableId){

        SchemaTable schemaTable = getTable(tableId);

        tableRepository.delete(schemaTable);
    }

    /**
     * DB에 저장하지 않고 단순히 새로운 컬럼 객체를 만들어서 반환하는 메서드
     * @param columnName: 생성할 컬럼 이름
     * @param type: 컬럼의 타입으로 AttributeType을 재사용한다.
     * @return 생성된 {@link SchemaColumn} 객체
     */
    public SchemaColumn createColumn(String columnName, AttributeType type) {
        return new SchemaColumn(columnName, type);
    }

    /**
     * 테이블에서 입력받은 컬럼 ID에 해당하는 특정 컬럼을 제거하고 DB에 반영한다.
     * @param tableId: 테이블 ID
     * @param columnId: 삭제하고자 하는 컬럼 ID
     * @throws IllegalArgumentException
     * <ul>
     * <li> {@link #getTable(Long)}: 테이블이 존재하지 않으면 발생
     * <li> {@link SchemaTable#removeColumn(Long)}: 테이블에 컬럼이 존재하지 않으면 발생
     * </ul>
     */
    @Transactional
    public void deleteColumnFromTable(Long tableId, Long columnId) {

        // find owner table
        SchemaTable owner = getTable(tableId);

        // remove column from owner table
        owner.removeColumn(columnId);
    }

    /**
     * 테이블에 컬럼을 추가한 후 DB에 반영한다.
     * @param tableId: 컬럼을 추가하고자 하는 테이블 ID
     * @param schemaColumn: 테이블에 추가하고자 하는 컬럼 객체
     * @throws IllegalArgumentException
     * <ul>
     * <li> {@link #getTable(Long)}: 테이블이 존재하지 않으면 발생
     * <li> {@link SchemaTable#addColumn(SchemaColumn)}: 테이블에 이미 동일한 이름의 컬럼이 존재하면 발생
     * </ul>
     */
    @Transactional
    public void addColumnToTable(Long tableId, SchemaColumn schemaColumn) {

        SchemaTable owner = getTable(tableId);

        owner.addColumn(schemaColumn);
    }


    /**
     * tableId를 전달받고 내부적으로 userId를 찾아내서 테이블 반환
     * @param tableId: 삭제할 테이블의 고유 ID
     * @throws IllegalArgumentException: 테이블이 존재하지 않으면 발생
     */
    public SchemaTable getTable(Long tableId){

        Long userId = SecurityUtil.getCurrentUserId();

        return tableRepository.findByIdAndUserIdWithColumns(tableId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Table not found"));
    }


    /**
     * ErdEngine에서 생성된 relationshipType을 relational model에 맞게 매핑해준다.
     * 부모 테이블의 PK를 참조하는 FK 컬럼을 생성하여 자식 테이블에 추가해주며 Not NULL과 Unique 제약조건을 선택적으로 추가해준다.
     * @param dominantsId: PK를 가지는 부모 테이블 ID
     * @param subordinateId: 부모 테이블을 참조하기 위해 FK를 생성해야 하는 자식 테이블 ID
     * @param type: 매핑되는 relationshipType 객체의 매핑 타입
     * @param needNotNull: True일 경우 FK에 자동으로 NOT NULL 제약 조건을 넣어준다.
     * @throws IllegalArgumentException
     * <ul>
     * <li> {@link #getTable(Long)}: 테이블이 존재하지 않으면 발생
     * <li> {@link SchemaTable#addColumn(SchemaColumn)}: 테이블에 이미 동일한 이름의 컬럼이 존재하면 발생
     * </ul>
     */
    @Transactional
    public void relationshipMapping(List<Long> dominantsId, Long subordinateId, RelationMappingType type, boolean needNotNull) {

        // dominant에 해당되는 테이블이 가지는 모든 pk들을 가져와서 그것들을 가리키는 fk를 생성한다.
        // subordinate 테이블에 fk로 추가한다.
        SchemaTable subordinateTable = getTable(subordinateId);

        for (Long dominantId : dominantsId) {

            // 부모 테이블을 가져온다.
            SchemaTable dominantTable = getTable(dominantId);

            // 부모 테이블에서 PK 컬럼을 찾는다.
            List<SchemaColumn> pkColumns = getTablesPks(dominantId);

            // PK를 참조하는 FK를 만들고 NOT NULL과 UNIQUE 제약 조건을 선택적으로 추가해준 후 자식 테이블에 컬럼을 추가한다.
            for (SchemaColumn pkColumn : pkColumns) {
                boolean needUnique = type == RelationMappingType.ONE_TO_ONE;
                SchemaColumn fkColumn = createFk(dominantTable, pkColumn, needUnique, needNotNull);

                if (type.isNeedsJuctionTable()) {
                    fkColumn.addConstraint(ConstraintFactory.createConstraint(ConstraintType.PRIMARY_KEY, null));
                }
                subordinateTable.addColumn(fkColumn);
            }
        }
    }

    /**
     * 삭제된 관계를 relational model에 반영한다.
     * 관계로 인해 생성된 FK를 제거하고 새롭게 생성된 테이블이 있다면 제거한다.
     * @param parentIds: 부모 테이블 ID
     * @param fkTableId: 자식 테이블 ID
     * @param type: 관계 매핑 타입
     * @throws IllegalArgumentException {@link #deleteTable(Long)}: 테이블을 삭제할 수 없을 때 발생
     */
    @Transactional
    public void removeRelationship(List<Long> parentIds, Long fkTableId, RelationMappingType type) {

        // junction table을 만든 관계였다면 아예 테이블 자체를 삭제한다.
        if (type.isNeedsJuctionTable()) {
            deleteTable(fkTableId);
            return;
        }

        for (Long parentId : parentIds) {

            SchemaTable fkSchemaTable = getTable(fkTableId);
            // 자식 테이블에서 부모 테이블을 가리키는 fk인 컬럼들을 찾아서 하나의 리스트로 모음
            List<Long> toRemoveColIds = fkSchemaTable.getSchemaColumns().stream()
                    .filter(col -> {
                        Constraint fkCon = col.getConstraint(ConstraintType.FOREIGN_KEY);
                        return fkCon instanceof ForeignKeyConstraint &&
                                ((ForeignKeyConstraint) fkCon).getReferenceEntityId().equals(parentId);
                    })
                    .map(SchemaColumn::getId)
                    .toList();

            // 찾은 fk 컬럼들 삭제
            toRemoveColIds.forEach(colId -> deleteColumnFromTable(fkTableId,colId));
        }
    }

    /**
     * 컬럼에 제약 조건을 추가한다.
     * @param constraint: 추가하고자 하는 제약 조건 객체
     * @param schemaColumn: 추가되고자 하는 컬럼 객체
     */
    @Transactional
    public void addConstraintToColumn(Constraint constraint, SchemaColumn schemaColumn) {
        schemaColumn.addConstraint(constraint);
    }

    /**
     * 컬럼에서 특정 제약조건을 제거한다.
     * @param type: 삭제하고자 하는 제약 조건 타입
     * @param schemaColumn: 제약 조건 삭제 대상 컬럼
     */
    @Transactional
    public void deleteConstraintFromColumn(ConstraintType type, SchemaColumn schemaColumn){
        schemaColumn.deleteConstraint(type);
    }

    /**
     * M : N과 N_ARY 매핑 타입의 관계 매핑을 위해 새로운 테이블을 생성한다.
     * @param name: 새롭게 생성될 테이블 이름
     * @return 생성된 {@link SchemaTable} 객체
     */
    @Transactional
    public SchemaTable createJunctionTable(String name) {

        Long userId = SecurityUtil.getCurrentUserId();

        SchemaTable junctionSchemaTable = new SchemaTable(name, userId);

        return tableRepository.save(junctionSchemaTable);
    }

    /**
     * 관계 매핑을 위해 FK를 생성한다.
     * @param dominantTable: 부모 테이블 객체
     * @param dominantPK: 부모 테이블의 PK인 컬럼 객체
     * @param needUnique: true면 FK에 UNIQUE 제약조건을 추가한다.
     * @param needNotNull: true면 FK에 NOT NULL 제약조건을 추가한다.
     * @return 생성된 {@link SchemaColumn} 객체
     * @throws IllegalArgumentException {@link #getTable(Long)}: 테이블을 찾지 못하면 발생
     * @throws NullPointerException 컬럼을 찾지 못하면 발생
     */
    @Transactional
    public SchemaColumn createFk(SchemaTable dominantTable, SchemaColumn dominantPK, boolean needUnique, boolean needNotNull) {

        if (dominantPK == null) {
            throw new NullPointerException("column not found");
        }

        // FK 컬럼의 이름을 설정한 후 컬럼 객체를 생성한다.
        String fkName = fkNameCreator(dominantTable, dominantPK);
        SchemaColumn fk = new SchemaColumn(fkName, dominantPK.getType());

        // FK 컬럼에 제약 조건들을 추가한다.
        Constraint con = ConstraintFactory.createConstraint(
                ConstraintType.FOREIGN_KEY,
                List.of(dominantTable.getId().toString(), dominantPK.getId().toString())
        );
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

    /**
     * 새롭게 생성될 FK 컬럼을 위한 이름을 생성해준다.
     * <p> 이름 생성 규칙:
     * <p>
     * <ul><li>부모 테이블의 PK이름 앞에 부모 테이블을 참조하고 있는 자식 테이블 숫자만큼 부모 테이블 이름의 첫 글자를 붙여준다.</ul>
     * @param dominantSchemaTable: 부모 테이블 객체
     * @param dominantPK: 부모 테이블 PK 컬럼 객체
     */
    public String fkNameCreator(SchemaTable dominantSchemaTable, SchemaColumn dominantPK) {
        String result = dominantSchemaTable.getTableName().substring(0, 1).toUpperCase();
        for (int i = 0; i < iterCount; i++) {
            result += dominantSchemaTable.getTableName().substring(0, 1).toUpperCase();
        }
        System.out.println(iterCount);
        iterCount++;
        return result + dominantPK.getName();
    }

    public List<SchemaColumn> getTablesPks(Long tableId){

        Long userId = SecurityUtil.getCurrentUserId();

        return tableRepository.findPrimaryKeysByTableId(tableId, userId);
    }

}
