package com.example.ERD_generator.application.schema.source.mapper;

import com.example.ERD_generator.application.schema.source.SchemaElementSourceType;

/**
 * Attribute source에 포함될 owner 식별 정보를 담는 값 객체이다.
 * <p>
 * owner id만으로는 엔티티/관계/상위 속성 중 무엇을 가리키는지 알 수 없으므로,
 * 후속 변환이 owner node id를 정확히 만들 수 있게 type을 함께 보관하기 위해 존재한다.
 */
public record AttributeOwner(
        Long id,
        SchemaElementSourceType type
) {
}
