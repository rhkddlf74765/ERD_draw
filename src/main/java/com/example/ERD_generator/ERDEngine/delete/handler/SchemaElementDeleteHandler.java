package com.example.ERD_generator.ERDEngine.delete.handler;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;

/**
 * 타입별 SchemaElement 삭제 로직을 분리하기 위한 전략 인터페이스다.
 */
public interface SchemaElementDeleteHandler<T extends SchemaElement> {

    /**
     * 전달된 SchemaElement 타입에 맞는 실제 삭제 작업을 수행한다.
     */
    void delete(T element);
}
