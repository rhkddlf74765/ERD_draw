package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;


public record AttributeConversionInput (
        String ownerName,
        Attribute attribute,
        Long userId
) {}

