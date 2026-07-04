package com.example.ERD_generator.application.schema.source;

/**
 * Relationship 참여자의 공용 source projection이다.
 * <p>
 * 관계 노드와 엔티티 노드를 연결하는 데 필요한 최소 참여자 정보를 독립적으로 전달하기 위해 존재한다.
 */
public record RelationshipParticipantSource(
        Long entityId,
        String entityName,
        CardinalitySource cardinality,
        ParticipationSource participation
) {
}
