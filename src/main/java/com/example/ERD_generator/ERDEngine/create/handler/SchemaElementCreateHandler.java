package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;

/**
 * 타입별 SchemaElement 생성 로직을 분리하기 위한 전략 인터페이스다.
 */
public interface SchemaElementCreateHandler<C extends CreateSchemaCommand> {

    /**
     * 이 handler가 전달된 생성 command를 처리할 수 있는지 판단한다.
     */
    boolean supports(CreateSchemaCommand command);

    /**
     * 생성 command를 사용해 실제 SchemaElement를 생성한다.
     */
    SchemaElement create(C command);
}
