package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class RelationalRepository {

    private final Map<UUID, SchemaTable> tables = new ConcurrentHashMap<>();
    // key = referenced table (have PK), value = referencing table (have Fk)
    private final Map<UUID, Set<UUID>> referenceTable = new ConcurrentHashMap<>();

    private final Map<UUID, UUID> columnToTableMap = new ConcurrentHashMap<>();
    // save table
    public void save(SchemaTable t) {tables.put(t.getId(), t);}

    // delete table. if there are referencing tables toward if, throw error
    public void delete(SchemaTable t) {
        if (isReferenced(t.getId())) {
            throw new IllegalArgumentException("Cannot delete referenced table " + t.getId());
        }
        tables.remove(t.getId());
    }

    public void addColumnToMap(UUID columnId, UUID tableId){
        columnToTableMap.put(columnId, tableId);
    }

    public void removeColumnToMap(UUID columnId){
        columnToTableMap.remove(columnId);
    }

    public UUID getOwnerTableId(UUID columnId) {
        return columnToTableMap.get(columnId);
    }

    // search Table by ID
    public SchemaTable getTable(UUID id) {return tables.get(id);}

    public SchemaTable getTableByName(String name) {
        for (SchemaTable schemaTable : tables.values()) {
            if (schemaTable.getTableName().equals(name)) {return schemaTable;}
        }
        return null;
    }

    // add reference info to reference table
    public void addReference(UUID parendId, UUID childID){
        referenceTable.computeIfAbsent(parendId, k -> new HashSet<>()).add(childID);
    }

    public void removeReference(UUID parendId, UUID childID){
        Set<UUID> references = referenceTable.get(parendId);
        if (references != null) {
            references.remove(childID);
            if (references.isEmpty()) {
                referenceTable.remove(parendId);
            }
        }
    }

    // if any table refernce the table, return true
    public boolean isReferenced(UUID tableId){
        Set<UUID> references = referenceTable.get(tableId);
        return references != null && !references.isEmpty();
    }

    public List<SchemaTable> getTables() {
        return new ArrayList<>(tables.values());
    }


}
