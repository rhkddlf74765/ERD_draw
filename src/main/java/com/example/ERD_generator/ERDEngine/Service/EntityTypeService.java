package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Repository.EntityTypeRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntityTypeService {

    private final EntityTypeRepository entityTypeRepository;

    public EntityTypeService(EntityTypeRepository entityTypeRepository) {
        this.entityTypeRepository = entityTypeRepository;
    }

    /*
        Create
     */
    @Transactional
    public EntityType createEntityType(String name) {

        // get UserId
        Long userId = SecurityUtil.getCurrentUserId();

        EntityType entityType = new EntityType(name, userId);

        return entityTypeRepository.save(entityType);
    }

    /*
        Get
     */
    // EntityType과 그것에 속한 모든 Attribute들을 반환
    public EntityType getEntityType(Long id) {

        // get UserId
        Long userId = SecurityUtil.getCurrentUserId();

        return entityTypeRepository.findByIdAndUserIdwithAttrs(id, userId).orElseThrow(() -> new IllegalArgumentException("EntityType with id " + id + " not found"));
    }

    public List<EntityType> getAllEntityTypes(Long userId) {
        return entityTypeRepository.findAllByUserId(userId);
    }

    // get All EntityType By UserId
    public List<EntityType> getAllEntityTypes() {

        Long userId = SecurityUtil.getCurrentUserId();

        return entityTypeRepository.findAllByUserId(userId);
    }

    /*
        Update
     */
    @Transactional
    public void updateEntityType(Long id, String newName){

        EntityType entityType = getEntityType(id);

        entityType.setName(newName);
    }

    /*
        Delete
     */
    @Transactional
    public void deleteEntityType(Long eId) {

        EntityType e = getEntityType(eId);

        entityTypeRepository.delete(e);
    }

    /*
        Associated Attribute
     */
    @Transactional
    public void addAttributeToEntityType(EntityType entity, Attribute attr) {

        entity.addAttribute(attr);
    }

    @Transactional
    public void removeAttributeFromEntityType(EntityType entity, Attribute attr) {

        entity.deleteAttribute(attr);
    }

    public void getAttributeFromEntityType(EntityType entity, Long attrId) {

    }
}
