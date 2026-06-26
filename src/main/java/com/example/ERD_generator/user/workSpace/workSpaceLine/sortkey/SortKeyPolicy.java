package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import java.util.List;

/**
 * Sort key 생성 요청을 받는다.
 */
public interface SortKeyPolicy {

    SortKey initialKey();

    SortKey generateBetween(SortKey previous, SortKey next);

    SortKey generateAfter(SortKey current);

    List<SortKey> generateRebalancedKeys(int sortKeyCount);
}
