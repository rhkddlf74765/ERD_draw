package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 워크스페이스 라인의 상대 순서를 표현하는 값 객체이다.
 * <p>
 * 인접 라인 사이에 큰 간격을 두고 키를 배정하여 중간 삽입 시 전체 라인 번호를 매번 다시 쓰지 않도록 한다.
 * 두 키 사이에 더 이상 새 키를 만들 수 없으면 {@link RebalncingRequiredException}을 발생시킨다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SortKey implements Comparable<SortKey> {

    private static final long MIN_VALUE = 0L;

    private static final long GAP = 1024L;

    @Column(name = "sort_key", nullable = false)
    private Long value;

    /**
     * 유효한 정렬 키를 생성한다.
     *
     * @param value 정렬 키 값
     */
    private SortKey(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("Sort key must not be null.");
        }

        if (value < MIN_VALUE) {
            throw new IllegalArgumentException("Sort key must not be less than MIN_VALUE.");
        }

        this.value = value;
    }

    /**
     * 지정한 값으로 정렬 키를 생성한다.
     *
     * @param value 정렬 키 값
     * @return 정렬 키
     */
    public static SortKey of(Long value) {
        return new SortKey(value);
    }

    /**
     * 첫 라인에 사용할 정렬 키를 생성한다.
     *
     * @return 초기 정렬 키
     */
    public static SortKey initial() {
        return new SortKey(MIN_VALUE);
    }

    /**
     * 현재 키 뒤에 배치할 다음 키를 생성한다.
     *
     * @return 현재 값에 기본 간격을 더한 정렬 키
     */
    public SortKey next() {
        return new SortKey(this.value + GAP);
    }

    /**
     * 정렬 키의 원시 값을 반환한다.
     *
     * @return 정렬 키 값
     */
    public Long getValue() {
        return value;
    }

    /**
     * 현재 키와 다음 키 사이에 들어갈 중간 키를 생성한다.
     *
     * @param other 현재 키보다 큰 다음 정렬 키
     * @return 두 키 사이의 중간 정렬 키
     */
    public SortKey midpoint(SortKey other) {
        if (this.value >= other.value) {
            throw new IllegalArgumentException("The current sort key must be less than the next one.");
        }

        long gap = other.value - this.value;

        if (gap <= 1) {
            throw new RebalncingRequiredException();
        }

        return new SortKey(this.value + gap / 2);
    }

    /**
     * 현재 키에 간격을 더한 새 키를 생성한다.
     *
     * @param gap 더할 간격
     * @return 새 정렬 키
     */
    public SortKey plus(long gap) {
        return new SortKey(this.value + gap);
    }

    /**
     * 전체 라인 재정렬에 사용할 균등 간격의 정렬 키 목록을 생성한다.
     *
     * @param count 생성할 키 개수
     * @return 재정렬된 정렬 키 목록
     */
    public static List<SortKey> rebalancedKeys(int count) {
        List<SortKey> keys = new ArrayList<>();

        long current = MIN_VALUE;

        for (int i = 0; i < count; i++) {
            keys.add(new SortKey(current));
            current += GAP;
        }

        return keys;
    }

    /**
     * 정렬 키 값을 기준으로 오름차순 비교한다.
     *
     * @param other 비교 대상 정렬 키
     * @return 비교 결과
     */
    @Override
    public int compareTo(SortKey other) {
        if (other == null) {
            return 1;
        }
        return Long.compare(this.value, other.value);
    }
}
