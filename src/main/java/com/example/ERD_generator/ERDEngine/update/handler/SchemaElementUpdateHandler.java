package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;

/**
 * 타입별 SchemaElement 수정 정책을 분리하기 위한 전략 인터페이스다.
 * 각 구현체가 in-place update 또는 replace 중 어떤 방식으로 수정할지 결정한다.
 */
public interface SchemaElementUpdateHandler<T extends SchemaElement> {

    /**
     * 기존 element와 update command를 사용해 타입별 수정 정책을 수행한다.
     */
    SchemaMutationResult.SchemaUpdateResult update(T existing, UpdateSchemaCommand command);
}
