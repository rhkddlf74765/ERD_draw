package relationalModel;

import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationshipType;
import application.dto.relationalSourceDTO.AttributeSourceDTO;
import application.dto.relationalSourceDTO.EntitySourceDTO;
import application.dto.relationalSourceDTO.RelationshipSourceDTO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RelationalService {
    private final RelationalRepository repo;

    public RelationalService(RelationalRepository repo) {
        this.repo = repo;
    }

    public void createTable(EntitySourceDTO source) {
        Table table = new Table(source.getName(), source.getId());
        repo.save(table);
    }

    public void createColumn(AttributeSourceDTO source) {
        // 특정 테이블에 컬럼을 바로 생성하여 추가하는 로직
        Column column = new Column(source.getName(), UUID.randomUUID(), source.getType());
        for (Constraint c : source.getConstraints()){
            addConstraintToColumn(c, column);
        }
        addColumnToTable(source.getEntityId(), column);
    }

    public void relationshipMapping(RelationshipSourceDTO source) {
        // 관계 타입(1:N, N:M 등)에 따른 매핑 로직 구현 필요
    }

    public void addColumnToTable(UUID tableId, Column column) {
        Table table = repo.getTable(tableId);
        // Repository의 Map.get()이 null을 반환할 경우 예외 발생
        if (table == null) {
            throw new IllegalArgumentException("table not found : " + tableId);
        }
        table.addColumn(column);
        repo.save(table);
    }

    public void deleteColumnToTable(UUID tableId, UUID columnId) {
        Table table = repo.getTable(tableId);
        if (table == null) {throw new IllegalArgumentException("Table not found");}
        table.removeColumn(columnId);
    }

    public void addConstraintToColumn(Constraint constraint, Column column) {
        column.addConstraint(constraint);
    }

    public void createJunctionTable(String name) {
        Table junctionTable = new Table(name, UUID.randomUUID());
        repo.save(junctionTable);
    }

    public Column createFk(UUID tableId, Column dominantPK) {
        // 외래키 컬럼 객체 생성 및 반환
        Table dominantTable = repo.getTable(tableId);
        String fkName = dominantTable.getTableName().substring(0, 1).toUpperCase() + dominantPK.getName();
        return new Column(fkName, UUID.randomUUID(), dominantPK.getType());
    }

}
