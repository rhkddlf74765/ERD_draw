package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LineGapSortKeyPolicy implements SortKeyPolicy {

    @Override
    public SortKey initialKey() {
        return SortKey.initial();
    }

    @Override
    public SortKey generateAfter(SortKey currentMaxKey) {
        if (currentMaxKey == null) {
            return initialKey();
        }

        return currentMaxKey.next();
    }

    @Override
    public SortKey generateBetween(SortKey previous, SortKey next) {
        if (previous == null && next == null) {
            return initialKey();
        }

        if (previous == null) {
            throw new IllegalStateException("앞쪽에 sortKey를 생성할 공간이 없습니다.");
        }

        if (next == null) {
            return generateAfter(previous);
        }

        return previous.midpoint(next);
    }

    @Override
    public List<SortKey> generateRebalancedKeys(int sortKeyCount) {
        return SortKey.rebalancedKeys(sortKeyCount);
    }
}
