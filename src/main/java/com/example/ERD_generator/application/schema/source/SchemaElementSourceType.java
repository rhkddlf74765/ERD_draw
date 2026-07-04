package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * SchemaElementSource의 공용 타입 분류값이다.
 * <p>
 * EntryType 전체가 아닌 source 변환 대상 타입만 표현해 owner 판별과 node id 생성 같은 후속 로직을
 * 명확하게 제한하기 위해 존재한다.
 */
public enum SchemaElementSourceType {
    ENTITY,
    RELATIONSHIP,
    ATTRIBUTE;

    /**
     * ERD 도메인의 EntryType을 source 계층의 타입으로 좁혀 변환한다.
     */
    public static SchemaElementSourceType fromEntryType(EntryType entryType) {
        return switch (entryType) {
            case ENTITY -> ENTITY;
            case RELATIONSHIP -> RELATIONSHIP;
            case ATTRIBUTE -> ATTRIBUTE;
            default -> throw new IllegalArgumentException("Unsupported entry type: " + entryType);
        };
    }
}
