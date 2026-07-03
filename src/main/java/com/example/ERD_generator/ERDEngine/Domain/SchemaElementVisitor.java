package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;

public interface SchemaElementVisitor<R> {

    R visitEntity(EntityType entity);

    R visitRelationship(RelationshipType relationship);

    R visitAttribute(Attribute attribute);
}
