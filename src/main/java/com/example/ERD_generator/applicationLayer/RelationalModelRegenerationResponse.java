package com.example.ERD_generator.applicationLayer;

public record RelationalModelRegenerationResponse(
        Long workspaceId,
        long mappedSchemaVersion,
        long relationalModelVersion,
        boolean regenerated
) {
}
