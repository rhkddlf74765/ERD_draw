package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Repository.EntityTypeRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class EntityTypeService {

    private final EntityTypeRepository entityTypeRepository;

    public EntityTypeService(EntityTypeRepository entityTypeRepository) {
        this.entityTypeRepository = entityTypeRepository;
    }

    @Transactional
    public EntityType createEntityType(String name) {

        EntityType entityType = new EntityType(name);
        return entityTypeRepository.save(entityType);
    }

    public EntityType getEntityTypeWithAttributes(Long id) {
        return entityTypeRepository.findEntityAndAttributesByEntityId(id).orElseThrow(() -> new IllegalArgumentException("EntityType with id " + id + " not found"));
    }

    @Transactional
    public void deleteEntityType(Long eId) {
        EntityType e = entityTypeRepository.findById(eId).orElse(null);
        if (e == null) {
            throw new IllegalArgumentException("EntityType with id " + eId + " not found");
        }

        entityTypeRepository.delete(e);
    }

    @Transactional
    public void addAttributeToEntityType(EntityType entity, Attribute attr) {

        entity.addAttribute(attr);
    }

    @Transactional
    public void removeAttributeFromEntityType(EntityType entity, Attribute attr) {

        entity.deleteAttribute(attr);
    }
}
