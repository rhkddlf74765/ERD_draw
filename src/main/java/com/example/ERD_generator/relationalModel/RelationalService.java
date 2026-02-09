package com.example.ERD_generator.relationalModel;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.FlagConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RelationalService {
    private final RelationalRepository repo;
    private static int iterCount = 0;

    public RelationalService(RelationalRepository repo) {
        this.repo = repo;
    }

    public void createTable(String tableName, UUID id) {
        Table table = new Table(tableName, id);
        repo.save(table);
    }

    public void deleteTable(UUID id){
        Table table = repo.getTable(id);
        repo.delete(table);
    }

    public Column createColumn(String columnName, AttributeType type, UUID id) {
        return new Column(columnName, id, type);
    }

    public void deleteColumn(UUID colId){
        UUID tableId = repo.getOwnerTableId(colId);
        deleteColumnToTable(tableId, colId);
    }

    public void addColumnToTable(UUID tableId, Column column) {
        Table table = repo.getTable(tableId);
        // Repository의 Map.get()이 null을 반환할 경우 예외 발생
        if (table == null) {
            throw new IllegalArgumentException("table not found : " + tableId);
        }
        table.addColumn(column);
        repo.addColumnToMap(column.getId(), tableId);
    }

    public void deleteColumnToTable(UUID tableId, UUID columnId) {
        Table table = repo.getTable(tableId);
        if (table == null) {throw new IllegalArgumentException("Table not found");}
        if (table.getColumn(columnId).hasConstraint(ConstraintType.PRIMARY_KEY) && repo.isReferenced(table.getId())) {
            throw new IllegalArgumentException("Column " + columnId + " is referenced by a primary key so cannot be deleted");
        }

        table.removeColumn(columnId);
        repo.removeColumnToMap(columnId);
    }

    public void relationshipMapping(List<UUID> dominantsId, UUID subordinateId, RelationMappingType type, boolean needNotNull) {
        // dominant에 해당되는 테이블이 가지는 모든 pk들을 가져와서 그것들을 가리키는 fk를 생성한 후
        // subordinate 테이블에 fk로 추가한다.
        List<Column> fks = new ArrayList<>();

        for (UUID dominantId : dominantsId) {
            List<UUID> pks = getTablesPksId(dominantId);
            if (pks == null) throw new IllegalArgumentException("No pks found for dominant " + repo.getTable(dominantId).getTableName());
            for (UUID pkId : pks) {
                boolean needUnique = type == RelationMappingType.ONE_TO_ONE;
                Column fk = createFk(dominantId, pkId, needUnique, needNotNull);
                fks.add(fk);

                // 핵심: 참조 관계 등록 (삭제 방지용)
                repo.addReference(dominantId, subordinateId);
            }
        }

        if (type.isNeedsJuctionTable()){
            fks.forEach(fk -> {
                // 모든 fk에 pk 제약조건을 부여
                addConstraintToColumn(new FlagConstraint(ConstraintType.PRIMARY_KEY), fk);
                addColumnToTable(subordinateId, fk);
            });
            return;
        }
        fks.forEach(fk -> addColumnToTable(subordinateId, fk));
    }
    public void removeRelationship(List<UUID> parentIds, UUID fkTableId, RelationMappingType type) {
        for (UUID parentId : parentIds) {
            // 1. 참조 맵에서 관계 해제
            repo.removeReference(parentId, fkTableId);
            Table fkTable = repo.getTable(fkTableId);
            // 2. 테이블에서 fk인 컬럼 삭제
            List<UUID> toRemoveColIds = fkTable.getColumns().stream()
                    .filter(col -> {
                        Constraint fkCon = col.getConstraint(ConstraintType.FOREIGN_KEY);
                        return fkCon instanceof ForeignKeyConstraint &&
                                ((ForeignKeyConstraint) fkCon).getReferenceEntityId().equals(parentId);
                    })
                    .map(Column::getId)
                    .toList();

            toRemoveColIds.forEach(colId -> deleteColumnToTable(fkTableId,colId));
        }
    }

    public void addConstraintToColumn(Constraint constraint, Column column) {
        column.addConstraint(constraint);
    }

    public void deleteConstraintFromColumn(ConstraintType type, Column column){
        column.deleteConstraint(type);
    }

    public Table createJunctionTable(String name, UUID id) {
        Table junctionTable = new Table(name, id);
        repo.save(junctionTable);
        return junctionTable;
    }

    public Column createFk(UUID tableId, UUID dominantPKId, boolean needUnique, boolean needNotNull) {
        // 외래키 컬럼 객체 생성 및 반환
        Table dominantTable = repo.getTable(tableId);
        Column dominantPK = dominantTable.getColumn(dominantPKId);

        int iterCount = 0;
        String fkName = fkNameCreator(dominantTable, dominantPK);

        Column fk = new Column(fkName, UUID.randomUUID(), dominantPK.getType());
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

    public String fkNameCreator(Table dominantTable, Column dominantPK) {
        String result = dominantTable.getTableName().substring(0, 1).toUpperCase();
        for (int i = 0; i < iterCount; i++) {
            result += dominantTable.getTableName().substring(0, 1).toUpperCase();
        }
        System.out.println(iterCount);
        iterCount++;
        return result + dominantPK.getName();
    }

    public Table getTableByName(String name){
        Table t = repo.getTableByName(name);
        if (t == null) {throw new IllegalArgumentException("table name not found");}
        return t;
    }

    public Table getTableById(UUID id){
        return repo.getTable(id);
    }

    public List<UUID> getTablesPksId(UUID id){
        Table t = repo.getTable(id);
        return t.getPrimaryKeys();
    }

    public RelationalRepository getRepository() {
        return repo;
    }

}
