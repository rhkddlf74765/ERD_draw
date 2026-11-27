package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}
