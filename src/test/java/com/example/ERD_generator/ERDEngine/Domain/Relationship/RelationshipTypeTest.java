package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.support.UnitTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("관계 타입")
class RelationshipTypeTest {

    @Test
    @DisplayName("같은 이름의 속성을 추가하면 중복 이름 오류가 발생한다")
    void rejectsDuplicateAttributeName() {
        // given
        RelationshipType relationship = new RelationshipType("Places", 1L);
        relationship.addAttribute(new SingleAttribute("orderedAt", 1L, AttributeType.DATE));

        // when & then
        assertThatThrownBy(() -> relationship.addAttribute(
                new SingleAttribute("orderedAt", 1L, AttributeType.DATE)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_ATTRIBUTE_NAME);
    }

    /**
     * 카디널리티를 차례로 받아 참여자가 그 순서인 관계를 만든다. 엔티티 이름은 E0, E1, ...이다.
     *
     * @param cardinalities 참여 순서대로의 카디널리티
     * @return 관계
     */
    private static RelationshipType relationshipOf(Cardinality... cardinalities) {
        List<RelationshipParticipant> participants = new ArrayList<>();
        for (int i = 0; i < cardinalities.length; i++) {
            participants.add(new RelationshipParticipant(
                    cardinalities[i], new EntityType("E" + i, 1L), Participation.PARTIAL));
        }
        RelationshipType relationship = new RelationshipType("R", 1L);
        relationship.setParticipants(participants);
        return relationship;
    }

    @Nested
    @DisplayName("연결 테이블의 키 (Chen 카디널리티)")
    class JunctionKeys {

        @Test
        @DisplayName("ONE이 없으면 모든 참여자가 PK이고 UNIQUE 조합은 없다")
        void allManyUsesEveryParticipant() {
            // given
            RelationshipType relationship = relationshipOf(Cardinality.MANY, Cardinality.MANY, Cardinality.MANY);

            // when & then
            assertThat(relationship.getKeyParticipantIndexes()).containsExactly(0, 1, 2);
            assertThat(relationship.getAlternateKeyParticipantIndexes()).isEmpty();
        }

        @Test
        @DisplayName("ONE이 하나면 그 참여자를 PK에서 뺀다")
        void singleOneIsExcludedFromKey() {
            // given
            RelationshipType relationship = relationshipOf(Cardinality.MANY, Cardinality.MANY, Cardinality.ONE);

            // when & then
            assertThat(relationship.getKeyParticipantIndexes()).containsExactly(0, 1);
            assertThat(relationship.getAlternateKeyParticipantIndexes()).isEmpty();
        }

        @Test
        @DisplayName("ONE이 여럿이면 마지막 ONE만 PK에서 빼고, 나머지 ONE마다 그 참여자를 뺀 조합이 UNIQUE가 된다")
        void lastOneIsExcludedAndOthersBecomeUnique() {
            // given
            RelationshipType relationship = relationshipOf(Cardinality.ONE, Cardinality.MANY, Cardinality.ONE);

            // when & then
            assertThat(relationship.getKeyParticipantIndexes()).containsExactly(0, 1);
            assertThat(relationship.getAlternateKeyParticipantIndexes()).containsExactly(List.of(1, 2));
        }

        @Test
        @DisplayName("모두 ONE이면 마지막을 뺀 조합이 PK이고 나머지 두 조합이 UNIQUE다")
        void allOneHasTwoAlternateKeys() {
            // given
            RelationshipType relationship = relationshipOf(Cardinality.ONE, Cardinality.ONE, Cardinality.ONE);

            // when & then
            assertThat(relationship.getKeyParticipantIndexes()).containsExactly(0, 1);
            assertThat(relationship.getAlternateKeyParticipantIndexes())
                    .containsExactly(List.of(1, 2), List.of(0, 2));
        }

        @Test
        @DisplayName("같은 엔티티가 반복 참여해도 엔티티가 아니라 참여 위치로 판단한다")
        void repeatedEntityIsJudgedByPosition() {
            // given
            EntityType course = new EntityType("Course", 1L);
            EntityType term = new EntityType("Term", 1L);
            RelationshipType relationship = new RelationshipType("R", 1L);
            relationship.setParticipants(List.of(
                    new RelationshipParticipant(Cardinality.MANY, course, Participation.PARTIAL),
                    new RelationshipParticipant(Cardinality.ONE, course, Participation.PARTIAL),
                    new RelationshipParticipant(Cardinality.MANY, term, Participation.PARTIAL)
            ));

            // when & then
            assertThat(relationship.getKeyParticipantIndexes()).containsExactly(0, 2);
        }
    }
}
