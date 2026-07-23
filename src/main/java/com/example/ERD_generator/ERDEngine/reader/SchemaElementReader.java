package com.example.ERD_generator.ERDEngine.reader;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement 계층의 조회 책임만 담당한다.
 * create/update/delete 클래스가 조회 로직을 직접 갖지 않도록 분리한다.
 */
public class SchemaElementReader {

    private final SchemaElementRepository schemaElementRepository;
    private final EntityTypeRepository entityTypeRepository;
    private final RelationshipRepository relationshipRepository;
    private final AttributeRepository attributeRepository;

    /**
     * ID로 SchemaElement를 조회한다.
     */
    public SchemaElement getSchemaElement(Long id) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        SchemaElement schemaElement = schemaElementRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid schemaElementId: " + id));

        return switch (schemaElement.getEntryType()) {
            case ENTITY -> getEntity(id);
            case RELATIONSHIP -> getRelationship(id);
            case ATTRIBUTE -> getAttribute(id);
            default -> schemaElement;
        };
    }

    /**
     * ID로 EntityType을 조회한다.
     */
    public EntityType getEntity(Long id) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid entityId: " + id));
    }

    /**
     * 이름으로 EntityType을 조회한다.
     */
    public EntityType getEntityByName(String name) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return entityTypeRepository.findByNameAndWorkspaceId(name, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("EntityType with name " + name + " not found"));
    }

    /**
     * ID로 RelationshipType을 조회한다.
     */
    public RelationshipType getRelationship(Long id) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return relationshipRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid relationshipId: " + id));
    }

    /**
     * ID로 Attribute를 조회한다.
     */
    public Attribute getAttribute(Long id) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return attributeRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid attributeId: " + id));
    }

    /**
     * Attribute가 속한 최상위 EntityType 또는 RelationshipType을 조회한다.
     */
    public SchemaElement getAttributeOwner(Long attributeId) {
        Long ownerId = attributeRepository.findRootOwnerId(attributeId)
                .orElseThrow(() -> new IllegalArgumentException("Attribute owner not found: " + attributeId));
        return getSchemaElement(ownerId);
    }

    /**
     * 부모 SchemaElement에서 이름이 일치하는 Attribute를 조회한다.
     */
    public Attribute getAttributeFromOwnerByName(String name, SchemaElement owner) {
        if (owner instanceof EntityType entity) {
            return entity.getAttributeByName(name);
        }
        if (owner instanceof RelationshipType relationship) {
            return relationship.getAttributeByName(name);
        }
        throw new IllegalArgumentException("Attribute owner must be EntityType or RelationshipType");
    }
}
