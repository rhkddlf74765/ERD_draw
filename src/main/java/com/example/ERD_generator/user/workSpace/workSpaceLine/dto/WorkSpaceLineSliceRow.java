package com.example.ERD_generator.user.workSpace.workSpaceLine.dto;

public record WorkSpaceLineSliceRow(
        String lineId,
        long sortKey,
        String content,
        int indent
) {
}
