package com.example.ERD_generator.ERDEngine.result;

import com.example.ERD_generator.application.schema.source.SchemaElementSource;

public record SchemaCreateResult(
        Long createdElementId,
        SchemaElementSource createdElement
) implements SchemaMutationResult {
}
