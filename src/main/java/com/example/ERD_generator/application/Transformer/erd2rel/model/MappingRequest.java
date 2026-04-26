package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;

public record MappingRequest<S extends SchemaElement>(
    S source,
    Long workspaceId
) {
    public MappingRequest {
        if (source == null || workspaceId == null) {
            throw new IllegalArgumentException("?곗씠???먮뒗 ?ъ슜???뺣낫 ?꾨씫");
        }

        if (!workspaceId.equals(source.getWorkspaceId())) {
            throw new IllegalArgumentException("?대떦 媛앹껜??????묎렐 沅뚰븳???놁쓬.");
        }
    }
}
