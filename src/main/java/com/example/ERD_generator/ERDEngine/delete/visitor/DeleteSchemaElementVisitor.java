package com.example.ERD_generator.ERDEngine.delete.visitor;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.delete.handler.AttributeDeleteHandler;
import com.example.ERD_generator.ERDEngine.delete.handler.EntityDeleteHandler;
import com.example.ERD_generator.ERDEngine.delete.handler.RelationshipDeleteHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement의 실제 타입에 맞는 delete handler를 호출하는 visitor다.
 */
public class DeleteSchemaElementVisitor implements SchemaElementVisitor<Void> {

    private final EntityDeleteHandler entityDeleteHandler;
    private final RelationshipDeleteHandler relationshipDeleteHandler;
    private final AttributeDeleteHandler attributeDeleteHandler;

    @Override
    /**
     * EntityType 삭제 handler로 위임한다.
     */
    public Void visitEntity(EntityType entity) {
        entityDeleteHandler.delete(entity);
        return null;
    }

    @Override
    /**
     * RelationshipType 삭제 handler로 위임한다.
     */
    public Void visitRelationship(RelationshipType relationship) {
        relationshipDeleteHandler.delete(relationship);
        return null;
    }

    @Override
    /**
     * Attribute 삭제 handler로 위임한다.
     */
    public Void visitAttribute(Attribute attribute) {
        attributeDeleteHandler.delete(attribute);
        return null;
    }
}
