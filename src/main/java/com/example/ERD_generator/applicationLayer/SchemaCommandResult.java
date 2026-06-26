package com.example.ERD_generator.applicationLayer;

import java.util.List;

public record SchemaCommandResult(
        String message,
        List<Integer> removedLineNumbers,
        List<String> changedLineIds,
        List<String> removedLineIds,
        List<Long> upsertElementIds,
        List<Long> removedElementIds,
        boolean syncDiagram,
        boolean rebaseRequired
) {
}
