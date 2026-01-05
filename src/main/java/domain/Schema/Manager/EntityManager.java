package domain.Schema.Manager;

import domain.Schema.Domain.EntityType;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
public class EntityManager {
    private final Map<String, EntityType> entityMap = new HashMap<>();

    public void addEntity(EntityType entity){
        if (isNameDuplicated(entity.getName())){
            throw new IllegalArgumentException(entity.getName() + " is already in entityMap");
        }
        entityMap.put(entity.getId(), entity);
    }

    public void deleteEntity(String entityid){
        EntityType entity = getEntity(entityid);
        entityMap.remove(entity.getId());
    }

    public EntityType getEntity(String id){
        EntityType entity = entityMap.get(id);
        if (entity == null){
            throw new IllegalArgumentException(id + " is not in entityMap");
        }
        return entity;
    }

    public EntityType getEntityByName(String name){
        for (EntityType entity : entityMap.values()){
            if (entity.getName().equals(name)){
                return entity;
            }
        }
        return null;
    }

    private boolean isNameDuplicated(String name) {
        return entityMap.containsKey(name);
    }

    public Collection<EntityType> getAllEntities() {
        return Collections.unmodifiableCollection(entityMap.values());
    }
}
