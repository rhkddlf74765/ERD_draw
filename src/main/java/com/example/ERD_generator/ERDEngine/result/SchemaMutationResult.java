package com.example.ERD_generator.ERDEngine.result;

import com.example.ERD_generator.application.schema.source.SchemaElementSource;

import java.util.List;

public sealed interface SchemaMutationResult {

    <R> R dispatchTo(SchemaMutationHandler<R> handler);

    /**
     * 1. 스키마 요소 생성 결과
     */
    record SchemaCreateResult(
            Long createdElementId,
            SchemaElementSource createdElement
    ) implements SchemaMutationResult {
        @Override
        public <R> R dispatchTo(SchemaMutationHandler<R> handler) {
            return handler.handle(this);
        }

    }

    /**
     * 2. 스키마 요소 수정 결과
     */
    record SchemaUpdateResult(
            boolean replaced,
            List<Long> removedElementIds,
            Long createdElementId,
            SchemaElementSource createdElement
    ) implements SchemaMutationResult {
        @Override
        public <R> R dispatchTo(SchemaMutationHandler<R> handler) {
            return handler.handle(this);
        }
    }

    /**
     * 3. 스키마 요소 삭제 결과
     */
    record SchemaDeleteResult(
            List<String> deletedLineIds,
            List<Long> deletedElementIds
    ) implements SchemaMutationResult {
        @Override
        public <R> R dispatchTo(SchemaMutationHandler<R> handler) {
            return handler.handle(this);
        }
    }

}
