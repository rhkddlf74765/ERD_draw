package com.example.ERD_generator.relationalModel.service;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RelationalService {

    private final SchemaTableRepository tableRepository;


    public void save(){

    }

    /**
     * 테이블 이름을 전달받아 테이블 객체를 생성한다.
     * 내부적으로 userId를 가져와서 사용한다.
     * @param tableName: 생성할 테이블 이름
     */
    @Transactional
    public SchemaTable createTable(String tableName) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return createTable(tableName, workspaceId);
    }

    @Transactional
    public SchemaTable createTable(String tableName, Long workspaceId) {
        SchemaTable schemaTable = new SchemaTable(tableName, workspaceId);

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
     * 테이블에 컬럼을 추가한 후 DB에 반영한다.
     * @param schemaColumn: 테이블에 추가하고자 하는 컬럼 객체
     * @throws IllegalArgumentException
     * <ul>
     * <li> {@link #getTable(Long)}: 테이블이 존재하지 않으면 발생
     * <li> {@link SchemaTable#addColumn(SchemaColumn)}: 테이블에 이미 동일한 이름의 컬럼이 존재하면 발생
     * </ul>
     */
    @Transactional
    public void addColumnToTable(Long tableId, SchemaColumn schemaColumn) {

        SchemaTable table = getTable(tableId);

        table.addColumn(schemaColumn);
    }

    @Transactional
    public void deleteColumnFromTable(Long tableId, Long colId) {
        SchemaTable table = getTable(tableId);

        table.getColumns().stream()
                .filter(c -> c.getId().equals(colId))
                .findFirst()
                .ifPresent(table::removeColumn);
    }


    /**
     * tableId를 전달받고 내부적으로 userId를 찾아내서 테이블 반환
     * @param tableId: 삭제할 테이블의 고유 ID
     * @throws IllegalArgumentException: 테이블이 존재하지 않으면 발생
     */
    public SchemaTable getTable(Long tableId){

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return tableRepository.findByIdAndWorkspaceIdWithColumns(tableId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Table not found"));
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
            List<Long> toRemoveColIds = fkSchemaTable.getColumns().stream()
                    .filter(col -> {
                        Constraint fkCon = col.getConstraint(ConstraintType.FOREIGN_KEY);
                        return fkCon instanceof ForeignKeyConstraint &&
                                ((ForeignKeyConstraint) fkCon).getReferenceTableId().equals(parentId);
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
     * M : N과 N_ARY 매핑 타입의 관계 매핑을 위해 새로운 테이블을 생성한다.
     * @param name: 새롭게 생성될 테이블 이름
     * @return 생성된 {@link SchemaTable} 객체
     */
    @Transactional
    public SchemaTable createJunctionTable(String name) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return createJunctionTable(name, workspaceId);
    }

    @Transactional
    public SchemaTable createJunctionTable(String name, Long workspaceId) {
        SchemaTable junctionSchemaTable = new SchemaTable(name, workspaceId);

        return tableRepository.save(junctionSchemaTable);
    }




    public List<SchemaColumn> getTablesPks(Long tableId){

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return tableRepository.findPrimaryKeysByTableId(tableId, workspaceId);
    }

}
