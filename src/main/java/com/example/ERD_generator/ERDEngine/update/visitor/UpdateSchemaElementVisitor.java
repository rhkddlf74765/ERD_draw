package com.example.ERD_generator.ERDEngine.update.visitor;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.ERDEngine.update.handler.AttributeUpdateHandler;
import com.example.ERD_generator.ERDEngine.update.handler.EntityUpdateHandler;
import com.example.ERD_generator.ERDEngine.update.handler.RelationshipUpdateHandler;
import lombok.RequiredArgsConstructor;

/**
 * 기존 SchemaElement의 실제 타입에 맞는 update handler를 호출하는 visitor다.
 */
@RequiredArgsConstructor
public class UpdateSchemaElementVisitor implements SchemaElementVisitor<SchemaUpdateResult> {

    private final UpdateSchemaCommand command;
    private final EntityUpdateHandler entityUpdateHandler;
    private final RelationshipUpdateHandler relationshipUpdateHandler;
    private final AttributeUpdateHandler attributeUpdateHandler;


    @Override
    /**
     * EntityType update handler로 수정 정책 수행을 위임한다.
     */
    public SchemaUpdateResult visitEntity(EntityType entity) {
        return entityUpdateHandler.update(entity, command);
    }

    @Override
    /**
     * RelationshipType update handler로 수정 정책 수행을 위임한다.
     */
    public SchemaUpdateResult visitRelationship(RelationshipType relationship) {
        return relationshipUpdateHandler.update(relationship, command);
    }

    @Override
    /**
     * Attribute update handler로 수정 정책 수행을 위임한다.
     */
    public SchemaUpdateResult visitAttribute(Attribute attribute) {
        return attributeUpdateHandler.update(attribute, command);
    }
}
