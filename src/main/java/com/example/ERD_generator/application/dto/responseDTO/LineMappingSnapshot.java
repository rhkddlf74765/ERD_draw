package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

public record LineMappingSnapshot(
        String lineId,
        int lineNumber,
        long sortKey,
        Long elementId,
        EntryType elementType
) {
}
