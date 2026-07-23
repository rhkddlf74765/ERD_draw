package com.example.ERD_generator.ERDEngine.result;

import java.util.List;

public record SchemaDeleteResult(
        List<String> deletedLineIds,
        List<Long> deletedElementIds
) implements SchemaMutationResult {
}
