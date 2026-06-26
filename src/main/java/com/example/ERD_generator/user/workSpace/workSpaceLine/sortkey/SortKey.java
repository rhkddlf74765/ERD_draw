package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 정렬 가능한 값을 표현한다.
 * <ul>
 * <li> Sort key를 생성한다.
 * <li> Sort key를 Rebalancing하는 로직을 담당한다.
 * <li> Sort key 생성 알고리즘을 담고있다.
 * <li> Sort key는 비교 가능하다.
 * </ul>
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SortKey implements Comparable<SortKey> {

    private static final long MIN_VALUE = 0L;

    private static final long GAP = 1024L;

    @Column(name = "sort_key", nullable = false)
    private Long value;


    private SortKey(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("sortkey는 null일 수 없음");
        }

        if (value < MIN_VALUE) {
            throw new IllegalArgumentException("sortkey는 MIN_VALUE보다 작을 수 없음");
        }

        this.value = value;
    }

    public static SortKey of(Long value) {
        return new SortKey(value);
    }

    public static SortKey initial() {
        return new SortKey(MIN_VALUE);
    }

    public SortKey next() {
        return new SortKey(this.value + GAP);
    }

    public Long getValue() {
        return value;
    }

    public SortKey midpoint(SortKey other) {
        if (this.value >= other.value) {
            throw new IllegalArgumentException("앞 sortKey는 뒤 sortKey보다 작아야 합니다.");
        }

        long gap = other.value - this.value;

        if (gap <= 1) {
            throw new RebalncingRequiredException();
        }

        return new SortKey(this.value + gap / 2);
    }

    public SortKey plus(long gap) {
        return new SortKey(this.value + gap);
    }

    public static List<SortKey> rebalancedKeys(int count) {
        List<SortKey> keys = new ArrayList<>();

        long current = MIN_VALUE;

        for (int i = 0; i < count; i++) {
            keys.add(new SortKey(current));
            current += GAP;
        }

        return keys;
    }

    @Override
    public int compareTo(SortKey other) {
        return Long.compare(this.value, other.value);
    }
}
