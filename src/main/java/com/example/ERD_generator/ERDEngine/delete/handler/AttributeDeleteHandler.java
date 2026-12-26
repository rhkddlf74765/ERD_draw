package com.example.ERD_generator.ERDEngine.delete.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * Attribute 삭제 책임을 담당하는 handler다.
 */
public class AttributeDeleteHandler implements SchemaElementDeleteHandler<Attribute> {

    private final AttributeRepository attributeRepository;
    private final SchemaElementReader schemaElementReader;

    @Override
    /**
     * Attribute를 부모와 분리한 뒤 삭제한다.
     */
    public void delete(Attribute element) {
        detachDeletionTarget(element);
        attributeRepository.delete(element);
    }

    /**
     * 지울 속성을 바로 위 소유자에서 떼어 낸다.
     * 복합 속성의 하위 속성이면 부모 속성에서, 아니면 같은 작업 공간의 엔티티나 관계에서 뗀다.
     *
     * @param deletionTarget 지울 속성
     * @throws IllegalArgumentException 소유 요소가 엔티티나 관계가 아닌 경우
     */
    private void detachDeletionTarget(Attribute deletionTarget) {
        Attribute compositeParentAttr = deletionTarget.getParentAttribute();
        if (compositeParentAttr != null) {
            compositeParentAttr.removeChild(deletionTarget);
            return;
        }

        SchemaElement owner = schemaElementReader.getAttributeOwner(
                deletionTarget.getId(),
                deletionTarget.getWorkspaceId()
        );
        if (owner instanceof EntityType entity) {
            entity.deleteAttribute(deletionTarget);
            return;
        }
        if (owner instanceof RelationshipType relationship) {
            relationship.deleteAttribute(deletionTarget);
            return;
        }
        throw new IllegalArgumentException("Attribute owner must be EntityType or RelationshipType");
    }
}
