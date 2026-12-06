package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.support.UnitTest;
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

    @Nested
    @DisplayName("1:1 관계에서 FK를 가질 쪽")
    class OneToOneForeignKeySide {

        private final EntityType member = new EntityType("Member", 1L);
        private final EntityType card = new EntityType("Card", 1L);

        @Test
        @DisplayName("첫 번째만 TOTAL이면 첫 번째 개체가 FK를 가진다")
        void firstTotalHoldsForeignKey() {
            // given
            RelationshipType has = oneToOne(Participation.TOTAL, Participation.PARTIAL);

            // when
            RelationshipParticipant subordinate = has.getSubordinate();

            // then
            assertThat(subordinate.getEntity()).isSameAs(member);
        }

        @Test
        @DisplayName("두 번째만 TOTAL이면 두 번째 개체가 FK를 가진다")
        void secondTotalHoldsForeignKey() {
            // given
            RelationshipType has = oneToOne(Participation.PARTIAL, Participation.TOTAL);

            // when
            RelationshipParticipant subordinate = has.getSubordinate();

            // then
            assertThat(subordinate.getEntity()).isSameAs(card);
        }

        @Test
        @DisplayName("참여 제약이 같으면 두 번째 개체가 FK를 가진다")
        void sameParticipationSecondHoldsForeignKey() {
            // given
            RelationshipType has = oneToOne(Participation.PARTIAL, Participation.PARTIAL);

            // when
            RelationshipParticipant subordinate = has.getSubordinate();

            // then
            assertThat(subordinate.getEntity()).isSameAs(card);
        }

        /**
         * Member와 Card가 ONE으로 참여하는 1:1 관계를 만든다.
         *
         * @param memberParticipation Member(첫 번째 참여자)의 참여 제약
         * @param cardParticipation   Card(두 번째 참여자)의 참여 제약
         * @return 매핑 타입과 역할이 정해진 관계
         */
        private RelationshipType oneToOne(Participation memberParticipation, Participation cardParticipation) {
            RelationshipType has = new RelationshipType("Has", 1L);
            has.setParticipants(List.of(
                    new RelationshipParticipant(Cardinality.ONE, member, memberParticipation),
                    new RelationshipParticipant(Cardinality.ONE, card, cardParticipation)));
            return has;
        }
    }
}
