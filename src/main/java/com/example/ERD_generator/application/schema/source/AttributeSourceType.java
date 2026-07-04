package com.example.ERD_generator.application.schema.source;

/**
 * Attribute source에서 사용하는 속성 분류값이다.
 * <p>
 * 구체 Attribute 하위 타입을 외부 변환 계층에 노출하지 않고도 단일/다중/복합 속성을 구분하기 위해 존재한다.
 */
public enum AttributeSourceType {
    SINGLE,
    MULTIVALUED,
    COMPOSITE
}
