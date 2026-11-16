package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.user.workSpace.WorkSpace;

public record WorkspaceCreatedResponse(
        Long id,
        String name,
        boolean selected,
        String sqlDialect,
        String createdAt,
        String updatedAt
) {
    public static WorkspaceCreatedResponse from(WorkSpace workSpace) {
        return new WorkspaceCreatedResponse(
                workSpace.getId(),
                workSpace.getName(),
                workSpace.isSelected(),
                workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString()
        );
    }
}
