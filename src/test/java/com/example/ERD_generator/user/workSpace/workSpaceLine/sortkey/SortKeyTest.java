package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인 정렬 키")
class SortKeyTest {

    @Test
    @DisplayName("initial creates zero key")
    void initial_createsZeroKey() {
        SortKey sortKey = SortKey.initial();

        assertThat(sortKey.getValue()).isZero();
    }

    @Test
    @DisplayName("of rejects null")
    void of_rejectsNull() {
        assertThatThrownBy(() -> SortKey.of(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("of rejects negative value")
    void of_rejectsNegativeValue() {
        assertThatThrownBy(() -> SortKey.of(-1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("next advances by the fixed gap")
    void next_advancesByFixedGap() {
        SortKey next = SortKey.initial().next();

        assertThat(next.getValue()).isEqualTo(1024L);
    }

    @Test
    @DisplayName("midpoint returns key between two ordered keys")
    void midpoint_returnsKeyBetweenOrderedKeys() {
        SortKey midpoint = SortKey.of(0L).midpoint(SortKey.of(1024L));

        assertThat(midpoint.getValue()).isEqualTo(512L);
    }

    @Test
    @DisplayName("midpoint rejects reversed order")
    void midpoint_rejectsReversedOrder() {
        assertThatThrownBy(() -> SortKey.of(1024L).midpoint(SortKey.of(0L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("midpoint requests rebalancing when there is no gap")
    void midpoint_requestsRebalancingWhenGapTooSmall() {
        assertThatThrownBy(() -> SortKey.of(10L).midpoint(SortKey.of(11L)))
                .isInstanceOf(RebalncingRequiredException.class);
    }

    @Test
    @DisplayName("plus adds the requested gap")
    void plus_addsRequestedGap() {
        SortKey sortKey = SortKey.of(500L).plus(24L);

        assertThat(sortKey.getValue()).isEqualTo(524L);
    }

    @Test
    @DisplayName("plus rejects result smaller than minimum")
    void plus_rejectsResultSmallerThanMinimum() {
        assertThatThrownBy(() -> SortKey.of(10L).plus(-11L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("rebalancedKeys returns sequential evenly spaced keys")
    void rebalancedKeys_returnsSequentialEvenlySpacedKeys() {
        List<SortKey> sortKeys = SortKey.rebalancedKeys(4);

        assertThat(sortKeys)
                .extracting(SortKey::getValue)
                .containsExactly(0L, 1024L, 2048L, 3072L);
    }

    @Test
    @DisplayName("rebalancedKeys returns empty list when count is zero")
    void rebalancedKeys_returnsEmptyListWhenCountIsZero() {
        assertThat(SortKey.rebalancedKeys(0)).isEmpty();
    }

    @Test
    @DisplayName("compareTo compares key values")
    void compareTo_comparesKeyValues() {
        assertThat(SortKey.of(0L).compareTo(SortKey.of(1024L))).isNegative();
        assertThat(SortKey.of(1024L).compareTo(SortKey.of(1024L))).isZero();
        assertThat(SortKey.of(2048L).compareTo(SortKey.of(1024L))).isPositive();
    }
}
