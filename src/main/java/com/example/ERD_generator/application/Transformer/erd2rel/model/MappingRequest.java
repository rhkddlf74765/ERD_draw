package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;

public record MappingRequest<S extends SchemaElement>(
    S source,
    Long userId
) {
    public MappingRequest {
        if (source == null || userId == null) {
            throw new IllegalArgumentException("데이터 또는 사용자 정보 누락");
        }

        if (!userId.equals(source.getUserId())) {
            throw new IllegalArgumentException("해당 객체에 대한 접근 권한이 없음.");
        }
    }
}
