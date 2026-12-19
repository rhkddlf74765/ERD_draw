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
     * 사용자가 선택한 작업 공간에서 ID로 SchemaElement를 조회한다.
     * 아직 작업 공간 id를 넘기지 않는 수정·삭제 경로용이며, 그 경로를 바꾸면 지운다(#47).
     *
     * @param id 요소 id
     * @return 타입별로 다시 조회한 요소
     * @throws IllegalArgumentException 선택한 작업 공간에 그 요소가 없는 경우
     */
    public SchemaElement getSchemaElement(Long id) {
        return getSchemaElement(id, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 ID로 SchemaElement를 조회한다.
     * 엔티티, 관계, 속성은 연관 객체를 함께 읽도록 타입별 조회로 다시 읽는다.
     *
     * @param id          요소 id
     * @param workspaceId 요소가 속해야 하는 작업 공간 id
     * @return 타입별로 다시 조회한 요소
     * @throws IllegalArgumentException 그 작업 공간에 요소가 없는 경우
     */
    public SchemaElement getSchemaElement(Long id, Long workspaceId) {
        SchemaElement schemaElement = schemaElementRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid schemaElementId: " + id));

        return switch (schemaElement.getEntryType()) {
            case ENTITY -> getEntity(id, workspaceId);
            case RELATIONSHIP -> getRelationship(id, workspaceId);
            case ATTRIBUTE -> getAttribute(id, workspaceId);
            default -> schemaElement;
        };
    }

    /**
     * 사용자가 선택한 작업 공간에서 ID로 EntityType을 조회한다.
     * 수정·삭제 경로를 바꾸면 지운다(#47).
     *
     * @param id 엔티티 id
     * @return 속성을 함께 읽은 엔티티
     * @throws IllegalArgumentException 선택한 작업 공간에 그 엔티티가 없는 경우
     */
    public EntityType getEntity(Long id) {
        return getEntity(id, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 ID로 EntityType을 속성과 함께 조회한다.
     *
     * @param id          엔티티 id
     * @param workspaceId 엔티티가 속해야 하는 작업 공간 id
     * @return 속성을 함께 읽은 엔티티
     * @throws IllegalArgumentException 그 작업 공간에 엔티티가 없는 경우
     */
    public EntityType getEntity(Long id, Long workspaceId) {
        return entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid entityId: " + id));
    }

    /**
     * 사용자가 선택한 작업 공간에서 이름으로 EntityType을 조회한다.
     * 관계 수정 경로를 바꾸면 지운다(#47).
     *
     * @param name 엔티티 이름
     * @return 이름이 같은 엔티티
     * @throws IllegalArgumentException 선택한 작업 공간에 그 이름의 엔티티가 없는 경우
     */
    public EntityType getEntityByName(String name) {
        return getEntityByName(name, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 이름으로 EntityType을 조회한다.
     *
     * @param name        엔티티 이름
     * @param workspaceId 엔티티가 속해야 하는 작업 공간 id
     * @return 이름이 같은 엔티티
     * @throws IllegalArgumentException 그 작업 공간에 그 이름의 엔티티가 없는 경우
     */
    public EntityType getEntityByName(String name, Long workspaceId) {
        return entityTypeRepository.findByNameAndWorkspaceId(name, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("EntityType with name " + name + " not found"));
    }

    /**
     * 사용자가 선택한 작업 공간에서 ID로 RelationshipType을 조회한다.
     * 수정·삭제 경로를 바꾸면 지운다(#47).
     *
     * @param id 관계 id
     * @return 관계
     * @throws IllegalArgumentException 선택한 작업 공간에 그 관계가 없는 경우
     */
    public RelationshipType getRelationship(Long id) {
        return getRelationship(id, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 ID로 RelationshipType을 조회한다.
     *
     * @param id          관계 id
     * @param workspaceId 관계가 속해야 하는 작업 공간 id
     * @return 관계
     * @throws IllegalArgumentException 그 작업 공간에 관계가 없는 경우
     */
    public RelationshipType getRelationship(Long id, Long workspaceId) {
        return relationshipRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid relationshipId: " + id));
    }

    /**
     * 사용자가 선택한 작업 공간에서 ID로 Attribute를 조회한다.
     * 수정·삭제 경로를 바꾸면 지운다(#47).
     *
     * @param id 속성 id
     * @return 속성
     * @throws IllegalArgumentException 선택한 작업 공간에 그 속성이 없는 경우
     */
    public Attribute getAttribute(Long id) {
        return getAttribute(id, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 ID로 Attribute를 조회한다.
     *
     * @param id          속성 id
     * @param workspaceId 속성이 속해야 하는 작업 공간 id
     * @return 속성
     * @throws IllegalArgumentException 그 작업 공간에 속성이 없는 경우
     */
    public Attribute getAttribute(Long id, Long workspaceId) {
        return attributeRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid attributeId: " + id));
    }

    /**
     * 사용자가 선택한 작업 공간에서 Attribute가 속한 최상위 EntityType 또는 RelationshipType을 조회한다.
     * 속성 삭제 경로를 바꾸면 지운다(#47).
     *
     * @param attributeId 속성 id
     * @return 속성의 최상위 소유 요소
     * @throws IllegalArgumentException 소유 요소가 없거나 선택한 작업 공간에 없는 경우
     */
    public SchemaElement getAttributeOwner(Long attributeId) {
        return getAttributeOwner(attributeId, SecurityUtil.getCurrentWorkspaceId());
    }

    /**
     * 주어진 작업 공간에서 Attribute가 속한 최상위 EntityType 또는 RelationshipType을 조회한다.
     *
     * @param attributeId 속성 id
     * @param workspaceId 속성이 속한 작업 공간 id
     * @return 속성의 최상위 소유 요소
     * @throws IllegalArgumentException 소유 요소가 없거나 그 작업 공간에 없는 경우
     */
    public SchemaElement getAttributeOwner(Long attributeId, Long workspaceId) {
        Long ownerId = attributeRepository.findRootOwnerId(attributeId)
                .orElseThrow(() -> new IllegalArgumentException("Attribute owner not found: " + attributeId));
        return getSchemaElement(ownerId, workspaceId);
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
