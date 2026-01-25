package com.example.ERD_generator.relationalModel;

import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class RelationalRepository {

    private final Map<UUID, Table> tables = new ConcurrentHashMap<>();
    // key = referenced table, value = referencing table
    private final Map<UUID, Set<UUID>> referenceTable = new ConcurrentHashMap<>();

    // save table
    public void save(Table t) {tables.put(t.getId(), t);}

    // delete table. if there are referencing tables toward if, throw error
    public void delete(Table t) {
        if (isReferenced(t.getId())) {
            throw new IllegalArgumentException("Cannot delete referenced table " + t.getId());
        }
        tables.remove(t.getId());
    }

    // search Table by ID
    public Table getTable(UUID id) {return tables.get(id);}

    public Table getTableByName(String name) {
        for (Table table : tables.values()) {
            if (table.getTableName().equals(name)) {return table;}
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

    public List<Table> getTables() {
        return new ArrayList<>(tables.values());
    }


}
