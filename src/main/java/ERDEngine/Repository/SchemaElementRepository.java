package ERDEngine.Repository;

import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class SchemaElementRepository {


    private final Map<String, EntityType> entities = new HashMap<>();
    private final Map<String, RelationshipType> relationships = new HashMap<>();

    public SchemaElementRepository() {}


    // ----------------------------------------
    // 엔티티 관련 기능
    // ----------------------------------------
    public void addEntity(EntityType entity) {
        if (entities.containsKey(entity.getId())) {
            throw new IllegalArgumentException("Duplicate Entity ID: " + entity.getId());
        }
        entities.put(entity.getId(), entity);
    }

    public EntityType getEntityById(String id) {
        return entities.get(id);
    }

    public EntityType getEntityByName(String name) {
        for (EntityType entity : entities.values()) {
            if (entity.getName().equals(name)) {
                return entity;
            }
        }
        return null;
    }

    public void removeEntity(String id) {
        EntityType entity = getEntityById(id);
        Set<RelationshipType> rels = entity.getRelationships();
        for (RelationshipType rel : rels) {

        }

        entity.deleteAllRelationships();


        entities.remove(id);
    }

    public List<EntityType> getAllEntities() {
        List<EntityType> result = new ArrayList<>();
        for (Map.Entry<String, EntityType> entry : entities.entrySet()) {
            result.add(entry.getValue());
        }
        return result;
    }

    public Set<RelationshipType> getRelationshipsForEntity(String entityId){
        EntityType entity = getEntityById(entityId);
        return entity.getRelationships();
    }

    // ----------------------------------------
    // relationship type 관련 기능
    // ----------------------------------------

    public void addRelationship(RelationshipType rel) {
        if (relationships.containsKey(rel.getId())) {
            throw new IllegalArgumentException("Duplicate Relationship ID: " + rel.getId());
        }

        relationships.put(rel.getId(), rel);
    }

    public RelationshipType getRelationshipById(String id) {
        return relationships.get(id);
    }

    public RelationshipType getRelationshipByName(String name) {
        for (RelationshipType relationship : relationships.values()) {
            if (relationship.getName().equals(name)) {
                return relationship;
            }
        }
        return null;
    }

    public void removeRelationship(String id) {
        relationships.remove(id);
    }

    public Collection<RelationshipType> getAllRelationships() {
        return Collections.unmodifiableCollection(relationships.values());
    }

    // ----------------------------------------
    // participant 기능
    // ----------------------------------------
//    public void addParticipant(RelationshipType relationshipType, RelationshipParticipant participant){
//        EntityType entity = participant.getEntity();
//
//        relationshipType.addParticipant(participant);
//        entity.addRelationship(relationshipType);
//
//    }
//
//    public void deleteParticipant(RelationshipType relationshipType, RelationshipParticipant participant){
//        EntityType entity = participant.getEntity();
//
//        relationshipType.deleteParticipant(participant);
//        entity.deleteRelationship(relationshipType);
//    }


    // ----------------------------------------
    // constraint 기능
    // ----------------------------------------



}
