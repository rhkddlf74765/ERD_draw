package com.example.ERD_generator.ERDEngine.command;

/**
 * SchemaElement 삭제를 요청하는 명령 객체다.
 * rootElementId를 기준으로 cascade 삭제 대상까지 함께 계산한다.
 */
public record DeleteSchemaCommand(
        Long rootElementId
) {
}
