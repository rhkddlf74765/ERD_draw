package com.example.ERD_generator.ERDEngine.Domain;

import java.util.UUID;

public class AttributeTransfer extends SchemaElement{
    private final Attribute attribute;
    private final UUID entityId;

    public AttributeTransfer(Attribute attribute, UUID entityId) {
        super(null);
        this.attribute = attribute;
        this.entityId = entityId;
    }

    public Attribute getAttribute() { return attribute; }
    public UUID getEntityId() { return entityId; }
}
