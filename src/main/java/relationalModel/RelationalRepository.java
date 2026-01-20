package relationalModel;

import ERDEngine.Domain.SchemaElement;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class RelationalRepository {

    private final Map<UUID, Table> tables = new ConcurrentHashMap<>();

    public void save(Table t) {tables.put(t.getId(), t);}
    public Table getTable(UUID id) {return tables.get(id);}


}
