package com.example.ERD_generator.applicationLayer;

public interface RelationalModelRegenerationUseCase {

    RelationalModelRegenerationResponse regenerate(Long userId, Long workspaceId);
}
