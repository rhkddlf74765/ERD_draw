package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * EntityType의 공용 source projection이다.
 * <p>
 * 엔티티 식별자와 이름만 필요한 변환 로직이 JPA 엔티티인 EntityType에 직접 의존하지 않도록 하기 위해 존재한다.
 */
public record EntityTypeSource(
        Long id,
        String name
) implements SchemaElementSource {

    @Override
    public EntryType type() {
        return EntryType.ENTITY;
    }
}
