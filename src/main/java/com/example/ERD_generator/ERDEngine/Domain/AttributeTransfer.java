package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

import java.util.UUID;

public class AttributeTransfer extends SchemaElement{
    private final Attribute attribute;
    private final Long parentId;

    public AttributeTransfer(Attribute attribute, Long entityId) {
        super(null, EntryType.ATTRIBUTETRANSFER, null);
        this.attribute = attribute;
        this.parentId = entityId;
    }

    public Attribute getAttribute() { return attribute; }
    public Long getParentId() { return parentId; }
}
