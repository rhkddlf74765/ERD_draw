package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * Attribute의 공용 source projection이다.
 * <p>
 * 속성 타입과 owner 정보를 함께 보관해 후속 변환 로직이 Attribute 부모 관계를
 * 다시 조회하지 않고도 소유 관계를 판단할 수 있도록 하기 위해 존재한다.
 */
public record AttributeSource(
        Long id,
        String name,
        AttributeSourceType attributeType,
        Long ownerId,
        EntryType ownerType,
        boolean primaryKey
) implements SchemaElementSource {

    public AttributeSource(
            Long id,
            String name,
            AttributeSourceType attributeType,
            Long ownerId,
            EntryType ownerType
    ) {
        this(
                id,
                name,
                attributeType,
                ownerId,
                ownerType,
                false
        );
    }

    @Override
    public EntryType type() {
        return EntryType.ATTRIBUTE;
    }
}
