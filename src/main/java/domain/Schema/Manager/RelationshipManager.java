package domain.Schema.Manager;

import domain.Schema.Domain.EntityType;
import domain.Schema.Domain.Relationship.Cardinality;
import domain.Schema.Domain.Relationship.Participation;
import domain.Schema.Domain.Relationship.RelationshipParticipant;
import domain.Schema.Domain.Relationship.RelationshipType;

public class RelationshipManager {


    /**
     * 사용자의 입력(A refer B)을 바탕으로 관계를 생성하고 주도권을 배정합니다.
     */
    public RelationshipType createRelationship(EntityType from, EntityType to,
                                               Cardinality cardFrom, Cardinality cardTo,
                                               Participation partFrom, Participation partTo) {

        RelationshipType relation = new RelationshipType("New Relation");

        // 1. 참여자 객체 생성
        RelationshipParticipant participantA = new RelationshipParticipant(cardFrom, from, partFrom);
        RelationshipParticipant participantB = new RelationshipParticipant(cardTo, to, partTo);

        // 2. 주도권 결정 로직 (Manager의 핵심 역할)
        // 규칙: 사용자 입력 순서(A -> B)를 존중하여 A를 Dominator로 설정
        relation.addDominator(participantA);
        relation.setDominant(participantB);

        // 3. 만약 특정 비즈니스 규칙(Total/Partial 등)에 의해 flip이 필요하다면 여기서 수행
        applyDominanceRules(relation);

        return relation;
    }
}
