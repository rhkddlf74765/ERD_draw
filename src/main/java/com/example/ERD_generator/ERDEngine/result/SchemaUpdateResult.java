package com.example.ERD_generator.ERDEngine.result;

import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import java.util.List;

public record SchemaUpdateResult(
        Long removedElementId,
        List<Long> removedElementIds,
        Long createdElementId,
        SchemaElementSource createdElement
) implements SchemaMutationResult {
}
