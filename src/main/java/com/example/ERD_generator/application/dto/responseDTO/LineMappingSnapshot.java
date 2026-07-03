package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;

public record LineMappingSnapshot(
        String lineId,
        long sortKey,
        Long elementId,
        EntryType elementType
) {
    public static LineMappingSnapshot from(WorkSpaceLine line) {
        return new LineMappingSnapshot(
                line.getLineId(),
                line.getSortKey().getValue(),
                line.getSchemaElement() == null ? null : line.getSchemaElement().getId(),
                line.getElementType()
        );
    }
}
