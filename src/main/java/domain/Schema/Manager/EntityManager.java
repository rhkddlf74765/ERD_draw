package domain.Schema.Manager;

import domain.Schema.Domain.Attribute;
import domain.Schema.Domain.Constraints.Constraint;
import domain.Schema.Domain.Constraints.ConstraintFactory;
import domain.Schema.Domain.Constraints.ConstraintType;
import domain.Schema.Domain.EntityType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EntityManager {
    private final Map<String, EntityType> entityMap = new HashMap<>();
    private final Set<String> entityNames = new HashSet<>();

    public void addEntity(EntityType entity){
        if (isNameDuplicated(entity.getName())){
            throw new IllegalArgumentException(entity.getName() + " is already in entityMap");
        }
        entityMap.put(entity.getId(), entity);
        entityNames.add(entity.getName());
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

    public EntityType getEntityByName(String name){
        for (EntityType entity : entityMap.values()){
            if (entity.getName().equals(name)){
                return entity;
            }
        }
        return null;
    }

    public void addConstraintToAttribute(String entityId, String attrId, ConstraintType type, String value){
        EntityType entity = getEntity(entityId);
        Attribute attr = entity.getAttribute(attrId);
        if (attr == null) throw new IllegalArgumentException("Attribute not found: "+attrId);

        Constraint con = ConstraintFactory.createConstraint(type, value);

        attr.addConstraint(con);

        if (type.equals(ConstraintType.PRIMARY_KEY)){
            entity.addPkInCache(attr);
        }
    }

    public void deleteConstraintToAttribute(String entityId, String attrId, ConstraintType type){
        EntityType entity = getEntity(entityId);
        Attribute attr = entity.getAttribute(attrId);
        if (attr == null) throw new IllegalArgumentException("Attribute not found: "+attrId);

        attr.deleteConstraint(type);

        if (type == ConstraintType.PRIMARY_KEY)
            entity.getPrimaryKeyCache().remove(attr);

    }



    private boolean isNameDuplicated(String name) {
        return entityNames.contains(name);
    }

    public Collection<EntityType> getAllEntities() {
        return Collections.unmodifiableCollection(entityMap.values());
    }
}
