package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import java.util.List;

/**
 * RelationshipType의 공용 source projection이다.
 * <p>
 * 관계 이름과 참여자/카디널리티 정보를 함께 전달해 다이어그램, 관계 분석 등 후속 기능이
 * RelationshipType 엔티티 그래프를 직접 탐색하지 않도록 하기 위해 존재한다.
 */
public record RelationshipSource(
        Long id,
        String name,
        List<RelationshipParticipantSource> participants
) implements SchemaElementSource {

    @Override
    public EntryType type() {
        return EntryType.RELATIONSHIP;
    }
}
