package com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey;

import java.util.List;

/**
 * 워크스페이스 라인 정렬 키를 생성하는 정책 인터페이스이다.
 */
public interface SortKeyPolicy {

    /**
     * 첫 라인에 사용할 정렬 키를 반환한다.
     *
     * @return 초기 정렬 키
     */
    SortKey initialKey();

    /**
     * 두 정렬 키 사이에 들어갈 새 정렬 키를 생성한다.
     *
     * @param previous 앞 라인의 정렬 키
     * @param next 뒤 라인의 정렬 키
     * @return 중간 정렬 키
     */
    SortKey generateBetween(SortKey previous, SortKey next);

    /**
     * 현재 마지막 키 뒤에 들어갈 새 정렬 키를 생성한다.
     *
     * @param current 현재 마지막 정렬 키
     * @return 뒤에 추가할 정렬 키
     */
    SortKey generateAfter(SortKey current);

    /**
     * 전체 라인을 재정렬할 때 사용할 정렬 키 목록을 생성한다.
     *
     * @param sortKeyCount 필요한 정렬 키 개수
     * @return 재정렬된 정렬 키 목록
     */
    List<SortKey> generateRebalancedKeys(int sortKeyCount);
}
