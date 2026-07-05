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
        Attribute deletionTarget = resolveDeletionTarget(element);
        detachDeletionTarget(deletionTarget);
        attributeRepository.delete(deletionTarget);
    }

    private Attribute resolveDeletionTarget(Attribute attr) {
        Attribute current = attr;

        while (current.getParentAttribute() != null
                && current.getParentAttribute().getChildAttributes().size() == 1) {
            current = current.getParentAttribute();
        }

        return current;
    }

    private void detachDeletionTarget(Attribute deletionTarget) {
        Attribute compositeParentAttr = deletionTarget.getParentAttribute();
        if (compositeParentAttr != null) {
            compositeParentAttr.removeChild(deletionTarget);
            return;
        }

        SchemaElement owner = schemaElementReader.getAttributeOwner(deletionTarget.getId());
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
