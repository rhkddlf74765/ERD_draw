package com.example.ERD_generator.relationalModel;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Table {
    private String tableName;
    private final UUID id;
    private List<Column> columns = new ArrayList<>();
    private List<UUID> primaryKeys;


    public Table(String name, UUID id) {
        tableName = name;
        this.id = id;
    }

    public void addColumn(Column column){
        if (isNameDuplicated(column.getName())) {throw new IllegalArgumentException("Column already exists");}
        if (column.hasConstraint(ConstraintType.PRIMARY_KEY)) {
            addPk(column.getId());
        }
        columns.add(column);
    }
    public void removeColumn(UUID columnId) {
        if (getColumn(columnId).hasConstraint(ConstraintType.PRIMARY_KEY)){removePk(columnId);}
        columns.remove(getColumn(columnId));
    }
    public Column getColumn(UUID id){
        for (Column column : columns) {
            if (column.getId().equals(id)) {
                return column;
            }
        }
        return null;
    }

    private boolean isNameDuplicated(String name){
        return columns.stream().anyMatch(c -> c.getName().equals(name));
    }

    public void addPk(UUID columnId){
        if (primaryKeys == null) {primaryKeys = new ArrayList<>();}

        for (UUID primaryKey : primaryKeys) {
            if (primaryKey.equals(columnId)) {
                throw new IllegalArgumentException("Primary key already exists");
            }
        }
        primaryKeys.add(columnId);
    }

    public void removePk(UUID columnId){
        if (primaryKeys == null) throw new IllegalArgumentException("Primary key not exists");

        primaryKeys.remove(columnId);

        if (primaryKeys.isEmpty()) {
            primaryKeys = null;
        }
    }

    // Getter들
    public UUID getId() { return id; }
    public String getTableName() { return tableName; }
    public List<Column> getColumns() { return columns; }
    public List<UUID> getPrimaryKeys() {
        return primaryKeys;
    }

}
