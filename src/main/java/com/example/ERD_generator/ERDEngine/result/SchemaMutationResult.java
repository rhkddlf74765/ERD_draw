package com.example.ERD_generator.ERDEngine.result;

public sealed interface SchemaMutationResult
        permits SchemaCreateResult, SchemaUpdateResult, SchemaDeleteResult {
}
