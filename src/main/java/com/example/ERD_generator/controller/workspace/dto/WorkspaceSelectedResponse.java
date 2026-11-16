package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.user.workSpace.WorkSpace;

public record WorkspaceSelectedResponse(
        Long id,
        boolean selected
) {
    public static WorkspaceSelectedResponse from(WorkSpace workSpace) {
        return new WorkspaceSelectedResponse(
                workSpace.getId(),
                workSpace.isSelected()
        );
    }
}
