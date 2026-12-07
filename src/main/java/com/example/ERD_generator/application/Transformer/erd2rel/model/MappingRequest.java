package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;

public record MappingRequest<S extends SchemaElement>(
    S source,
    Long workspaceId
) {
    /**
     * 매핑할 스키마 요소와 작업 공간을 받아 둘이 같은 작업 공간인지 확인한다.
     *
     * @param source      매핑할 스키마 요소
     * @param workspaceId 요청한 작업 공간 id
     * @throws IllegalArgumentException 둘 중 하나가 없거나, 요소가 다른 작업 공간의 것인 경우
     */
    public MappingRequest {
        if (source == null || workspaceId == null) {
            throw new IllegalArgumentException("Source element or workspace id is missing");
        }

        if (!workspaceId.equals(source.getWorkspaceId())) {
            throw new IllegalArgumentException("The source element does not belong to this workspace.");
        }
    }
}
