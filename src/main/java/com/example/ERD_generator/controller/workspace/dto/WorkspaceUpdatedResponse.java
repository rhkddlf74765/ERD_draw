package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.user.workSpace.WorkSpace;

public record WorkspaceUpdatedResponse(
        Long id,
        String name,
        boolean selected,
        String sqlDialect,
        String updatedAt
) {
    public static WorkspaceUpdatedResponse from(WorkSpace workSpace) {
        return new WorkspaceUpdatedResponse(
                workSpace.getId(),
                workSpace.getName(),
                workSpace.isSelected(),
                workSpace.getSqlDialect().name(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString()
        );
    }
}
