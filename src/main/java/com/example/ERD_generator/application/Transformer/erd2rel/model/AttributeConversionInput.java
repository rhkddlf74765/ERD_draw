package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;


public record AttributeConversionInput (
        String ownerTableName,
        Attribute attribute,
        Long userId
) {}

