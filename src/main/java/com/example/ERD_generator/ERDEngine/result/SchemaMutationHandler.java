package com.example.ERD_generator.ERDEngine.result;

public interface SchemaMutationHandler<R> {
    R handle(SchemaMutationResult.SchemaCreateResult schemaCreateResult);
    R handle(SchemaMutationResult.SchemaDeleteResult schemaDeleteResult);
    R handle(SchemaMutationResult.SchemaUpdateResult schemaUpdateResult);

}
