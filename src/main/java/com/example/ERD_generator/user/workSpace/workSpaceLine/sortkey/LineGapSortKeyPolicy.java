package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 라인 사이에 일정 간격을 둔 정렬 키를 생성하는 기본 정책이다.
 */
@Component
public class LineGapSortKeyPolicy implements SortKeyPolicy {

    /**
     * 첫 라인에 사용할 정렬 키를 반환한다.
     *
     * @return 초기 정렬 키
     */
    @Override
    public SortKey initialKey() {
        return SortKey.initial();
    }

    /**
     * 현재 마지막 라인 뒤에 배치할 정렬 키를 생성한다.
     *
     * @param currentMaxKey 현재 마지막 라인의 정렬 키
     * @return 뒤에 추가할 정렬 키
     */
    @Override
    public SortKey generateAfter(SortKey currentMaxKey) {
        if (currentMaxKey == null) {
            return initialKey();
        }

        return currentMaxKey.next();
    }

    /**
     * 앞 라인과 뒤 라인 사이에 들어갈 정렬 키를 생성한다.
     *
     * @param previous 앞 라인의 정렬 키
     * @param next 뒤 라인의 정렬 키, 마지막에 삽입하면 null
     * @return 새 정렬 키
     */
    @Override
    public SortKey generateBetween(SortKey previous, SortKey next) {
        if (previous == null && next == null) {
            return initialKey();
        }

        if (previous == null) {
            throw new IllegalStateException("No room to create a sort key before the first line.");
        }

        if (next == null) {
            return generateAfter(previous);
        }

        return previous.midpoint(next);
    }

    /**
     * 재정렬에 사용할 정렬 키를 균등 간격으로 다시 만든다.
     *
     * @param sortKeyCount 생성할 정렬 키 개수
     * @return 재정렬된 정렬 키 목록
     */
    @Override
    public List<SortKey> generateRebalancedKeys(int sortKeyCount) {
        return SortKey.rebalancedKeys(sortKeyCount);
    }
}
