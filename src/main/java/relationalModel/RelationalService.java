package relationalModel;

import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationshipType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RelationalService {
    private final RelationalRepository repo;

    public RelationalService(RelationalRepository repo) {
        this.repo = repo;
    }

    public void createTable(EntityType e) {
        Table table = new Table(e);
        repo.save(table);
    }

    public void createJuctionTable(String name){

    }

    public Column createFk(UUID tableId, String columnName){

    }

}
