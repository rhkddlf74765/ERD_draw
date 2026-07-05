package com.example.ERD_generator.ERDEngine.result;

import java.util.List;

public record SchemaDeleteResult(
        Long deletedRootElementId,
        List<Long> deletedElementIds
) implements SchemaMutationResult {
}
