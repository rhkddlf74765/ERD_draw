package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.response;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

public record WorkSpaceLineResponse(
        String lineId,
        int lineNumber,
        long sortKey,
        String content,
        int indent,
        EntryType elementType
) {
}
