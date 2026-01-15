package ERDEngine.Manager;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Factory.ConstraintFactory;
import common.type.ConstraintType;
import ERDEngine.Domain.EntityType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EntityManager {

    // <entityId, EntityType object>
    private final Map<String, EntityType> entityMap = new HashMap<>();
    private final Set<String> entityNames = new HashSet<>();

    public String addEntity(EntityType entity){
        if (isNameDuplicated(entity.getName())){
            throw new IllegalArgumentException(entity.getName() + " is already in entityMap");
        }
        entityMap.put(entity.getId(), entity);
        entityNames.add(entity.getName());
        return entity.getId();
    }

    public void deleteEntity(String entityid){
        EntityType entity = getEntity(entityid);
        entityMap.remove(entity.getId());
        entityNames.remove(entity.getName());
    }

    public EntityType getEntity(String id){
        EntityType entity = entityMap.get(id);
        if (entity == null){
            throw new IllegalArgumentException(id + " is not in entityMap");
        }
        return entity;
    }

    public void addAttribute(String entityId, Attribute attr){
        EntityType entity = getEntity(entityId);
        entity.addAttribute(attr);
    }

    public void deleteAttribute(String entityId, Attribute attr){
        EntityType entity = getEntity(entityId);
        entity.deleteAttribute(attr.getId());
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
        return entityNames.contains(name);
    }

    public Collection<EntityType> getAllEntities() {
        return Collections.unmodifiableCollection(entityMap.values());
    }
}
