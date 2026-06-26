package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

public record LineCommandPatch(
        String type,
        String lineId,
        Integer lineNumber,
        Long sortKey,
        String content,
        Integer indent,
        Long elementId,
        EntryType elementType
) {
    public static LineCommandPatch insert(LineStateResponse line) {
        return new LineCommandPatch(
                "insert_line",
                line.lineId(),
                line.lineNumber(),
                line.sortKey(),
                line.content(),
                line.indent(),
                null,
                null
        );
    }

    public static LineCommandPatch update(LineStateResponse line) {
        return new LineCommandPatch(
                "update_line",
                line.lineId(),
                line.lineNumber(),
                line.sortKey(),
                line.content(),
                line.indent(),
                null,
                null
        );
    }

    public static LineCommandPatch remove(String lineId) {
        return new LineCommandPatch(
                "remove_line",
                lineId,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    public static LineCommandPatch updateMapping(LineMappingSnapshot mapping) {
        return new LineCommandPatch(
                "update_mapping",
                mapping.lineId(),
                mapping.lineNumber(),
                mapping.sortKey(),
                null,
                null,
                mapping.elementId(),
                mapping.elementType()
        );
    }
}
