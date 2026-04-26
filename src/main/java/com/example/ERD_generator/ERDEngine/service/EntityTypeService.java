package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntityTypeService {

    private final EntityTypeRepository entityTypeRepository;

    public EntityTypeService(EntityTypeRepository entityTypeRepository) {
        this.entityTypeRepository = entityTypeRepository;
    }

    /**
     * EntityType을 생성하여 DB에 저장한 후 생성된 객체를 반환한다.
     * @param name 생성을 위해 필요한 EntityType 이름
     * @return 생성된 {@link EntityType} 객체
     */
    @Transactional
    public EntityType createEntityType(String name) {

        // get UserId
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        isDuplicateName(name);

        EntityType entityType = new EntityType(name, workspaceId);

        return entityTypeRepository.save(entityType);
    }

    /**
     * {@code Join Fetch} EntityType과 그것에 속한 모든 Attribute들을 반환한다.
     * @param id EntityType의 ID
     * @return 조회된 {@link EntityType} 객체
     * @throws IllegalArgumentException 조회되지 않을 시 발생
     */
    public EntityType getEntityType(Long id) {

        // get UserId
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(id, workspaceId).orElseThrow(() -> new IllegalArgumentException("EntityType with id " + id + " not found"));
    }

    public EntityType getEntityByName(String entityName) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return entityTypeRepository.findByNameAndWorkspaceId(entityName, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("EntityType with name " + entityName + " not found"));
    }

    /**
     * 특정 사용자가 생성한 모든 EntityType 객체들을 반환한다.
     * @param userId 유저 ID
     * @return 저장된 모든 {@link EntityType} 객체가 담긴 {@link List}
     */
    public List<EntityType> getAllEntityTypes(Long workspaceId) {
        return entityTypeRepository.findAllByWorkspaceId(workspaceId);
    }

    /**
     * EntityType의 이름을 변경한다.
     * @param id EntityType의 ID
     * @param newName 새로운 이름
     */
    @Transactional
    public void updateEntityTypeName(Long id, String newName){

        isDuplicateName(newName);

        EntityType entityType = getEntityType(id);

        entityType.setName(newName);
    }

    private void isDuplicateName(String newName) {
        if (entityTypeRepository.findByNameAndWorkspaceId(newName, SecurityUtil.getCurrentWorkspaceId()).isPresent()) {
            throw new IllegalArgumentException("EntityType with name " + newName + " already exists");
        }
    }

    /**
     * 특정 EntityType을 삭제한다.
     * <p>
     *     <b>[반드시]</b>
     *     <p>cascading 설정에 의해 EntityType을 삭제하기 전에 이를 참조하고 있는
     *     {@link RelationshipParticipant}
     *     객체부터 삭제되어야 한다.
     * </p>
     * @param eId EntityID
     */
    @Transactional
    public void deleteEntityType(Long eId) {

        EntityType e = getEntityType(eId);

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

    public Attribute getAttributeFromEntityType(EntityType entity, Long attrId) {
        return entity.getAttribute(attrId);
    }

}
