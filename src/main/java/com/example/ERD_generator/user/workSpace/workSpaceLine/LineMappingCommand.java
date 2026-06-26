package com.example.ERD_generator.user.workSpace.workSpaceLine;

public record LineMappingCommand(
        Long workspaceId,
        String content,
        Integer lineNumber,
        Long currentElementId
) {
}
