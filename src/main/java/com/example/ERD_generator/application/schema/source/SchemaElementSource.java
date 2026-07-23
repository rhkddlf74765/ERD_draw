package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * ERD 도메인 객체를 외부 기능이 재사용할 수 있도록 축약한 공용 source projection이다.
 * <p>
 * 다이어그램뿐 아니라 검증, 응답 조립, 로그, 다른 변환 파이프라인에서도 {@code SchemaElement} 엔티티에
 * 직접 의존하지 않고 필요한 정보만 사용할 수 있게 하기 위해 존재한다.
 */
public sealed interface SchemaElementSource
        permits EntityTypeSource, RelationshipSource, AttributeSource {

    Long id();

    String name();

    EntryType type();
}
