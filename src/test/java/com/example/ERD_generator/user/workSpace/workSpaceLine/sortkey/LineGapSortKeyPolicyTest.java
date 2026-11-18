package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("간격 기반 라인 정렬 키 정책")
class LineGapSortKeyPolicyTest {

    private final LineGapSortKeyPolicy sortKeyPolicy = new LineGapSortKeyPolicy();

    @Test
    @DisplayName("initialKey returns initial sort key")
    void initialKey_returnsInitialSortKey() {
        assertThat(sortKeyPolicy.initialKey().getValue()).isZero();
    }

    @Test
    @DisplayName("generateAfter returns initial key when current key is null")
    void generateAfter_returnsInitialWhenCurrentKeyIsNull() {
        assertThat(sortKeyPolicy.generateAfter(null).getValue()).isZero();
    }

    @Test
    @DisplayName("generateAfter returns next sort key after current")
    void generateAfter_returnsNextSortKey() {
        SortKey next = sortKeyPolicy.generateAfter(SortKey.of(1024L));

        assertThat(next.getValue()).isEqualTo(2048L);
    }

    @Test
    @DisplayName("generateBetween returns initial key when both bounds are null")
    void generateBetween_returnsInitialWhenBothBoundsAreNull() {
        assertThat(sortKeyPolicy.generateBetween(null, null).getValue()).isZero();
    }

    @Test
    @DisplayName("generateBetween returns key after previous when next is null")
    void generateBetween_returnsKeyAfterPreviousWhenNextIsNull() {
        SortKey generated = sortKeyPolicy.generateBetween(SortKey.of(1024L), null);

        assertThat(generated.getValue()).isEqualTo(2048L);
    }

    @Test
    @DisplayName("generateBetween returns midpoint when both bounds exist")
    void generateBetween_returnsMidpointWhenBoundsExist() {
        SortKey generated = sortKeyPolicy.generateBetween(SortKey.of(0L), SortKey.of(1024L));

        assertThat(generated.getValue()).isEqualTo(512L);
    }

    @Test
    @DisplayName("generateBetween rejects creating a key before the first line")
    void generateBetween_rejectsMissingPreviousBound() {
        assertThatThrownBy(() -> sortKeyPolicy.generateBetween(null, SortKey.of(1024L)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("generateRebalancedKeys returns evenly spaced keys")
    void generateRebalancedKeys_returnsEvenlySpacedKeys() {
        List<SortKey> sortKeys = sortKeyPolicy.generateRebalancedKeys(3);

        assertThat(sortKeys)
                .extracting(SortKey::getValue)
                .containsExactly(0L, 1024L, 2048L);
    }
}
