package com.example.ERD_generator.application.Transformer.erd2rel.model;

import java.util.List;

/**
 * 연결 테이블(M:N, N항)의 PK와 UNIQUE를 어느 FK로 구성할지 나타낸다.
 * 위치는 {@link KeySpec#dominantTableName()}의 순서(관계의 참여 순서)를 기준으로 한다.
 *
 * @param primaryKeyIndexes PK에 넣을 참여자 위치
 * @param uniqueKeyIndexes UNIQUE로 묶을 참여자 위치 조합
 */
public record JunctionKeyLayout(
        List<Integer> primaryKeyIndexes,
        List<List<Integer>> uniqueKeyIndexes
) {

    /**
     * 목록을 바꿀 수 없는 복사본으로 저장한다.
     */
    public JunctionKeyLayout {
        primaryKeyIndexes = List.copyOf(primaryKeyIndexes);
        uniqueKeyIndexes = uniqueKeyIndexes.stream().map(List::copyOf).toList();
    }
}
