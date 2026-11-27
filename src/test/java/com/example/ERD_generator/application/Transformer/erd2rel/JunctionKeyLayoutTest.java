package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.application.Transformer.erd2rel.model.JunctionKeyLayout;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.support.UnitTest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.example.ERD_generator.common.type.Cardinality.MANY;
import static com.example.ERD_generator.common.type.Cardinality.ONE;
import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("연결 테이블의 키 구성 (Chen 카디널리티)")
class JunctionKeyLayoutTest {

    /**
     * 카디널리티 목록으로 키 구성을 계산한다.
     *
     * @param cardinalities 참여 순서대로의 카디널리티
     * @return 키 구성
     */
    private static JunctionKeyLayout layoutOf(Cardinality... cardinalities) {
        return JunctionKeyLayout.fromCardinalities(List.of(cardinalities));
    }

    @Test
    @DisplayName("ONE이 없으면 모든 참여자가 PK이고 UNIQUE 조합은 없다")
    void allManyUsesEveryParticipant() {
        // when
        JunctionKeyLayout layout = layoutOf(MANY, MANY, MANY);

        // then
        assertThat(layout.primaryKeyIndexes()).containsExactly(0, 1, 2);
        assertThat(layout.uniqueKeyIndexes()).isEmpty();
    }

    @Test
    @DisplayName("M:N 관계는 두 참여자가 모두 PK다")
    void manyToManyUsesBothParticipants() {
        // when
        JunctionKeyLayout layout = layoutOf(MANY, MANY);

        // then
        assertThat(layout.primaryKeyIndexes()).containsExactly(0, 1);
    }

    @Test
    @DisplayName("ONE이 하나면 그 참여자를 PK에서 뺀다")
    void singleOneIsExcludedFromKey() {
        // when
        JunctionKeyLayout layout = layoutOf(MANY, MANY, ONE);

        // then
        assertThat(layout.primaryKeyIndexes()).containsExactly(0, 1);
        assertThat(layout.uniqueKeyIndexes()).isEmpty();
    }

    @Test
    @DisplayName("ONE이 여럿이면 마지막 ONE만 PK에서 빼고, 나머지 ONE마다 그 참여자를 뺀 조합이 UNIQUE가 된다")
    void lastOneIsExcludedAndOthersBecomeUnique() {
        // when
        JunctionKeyLayout layout = layoutOf(ONE, MANY, ONE);

        // then
        assertThat(layout.primaryKeyIndexes()).containsExactly(0, 1);
        assertThat(layout.uniqueKeyIndexes()).containsExactly(List.of(1, 2));
    }

    @Test
    @DisplayName("모두 ONE이면 마지막을 뺀 조합이 PK이고 나머지 두 조합이 UNIQUE다")
    void allOneHasTwoAlternateKeys() {
        // when
        JunctionKeyLayout layout = layoutOf(ONE, ONE, ONE);

        // then
        assertThat(layout.primaryKeyIndexes()).containsExactly(0, 1);
        assertThat(layout.uniqueKeyIndexes()).containsExactly(List.of(1, 2), List.of(0, 2));
    }
}
