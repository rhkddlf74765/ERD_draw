package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.common.type.Cardinality;
import java.util.ArrayList;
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

    /**
     * 참여자의 카디널리티(Chen 표기)로 연결 테이블의 PK와 UNIQUE 구성을 정한다.
     * Chen 표기에서 ONE인 참여자 E는 "E를 뺀 나머지 참여자 조합이 E를 하나로 정한다"는 뜻이다(ER 쪽 사실).
     * 관계형으로 바꿀 때는 마지막에 쓴 ONE 참여자를 PK에서 빼고, 나머지 ONE 참여자마다 그 참여자를 뺀 조합을 UNIQUE로 둔다(매핑 정책).
     * 두 개 이상을 함께 빼면 남은 조합이 행을 하나로 정하지 못하므로 PK에서는 하나만 뺀다.
     *
     * @param cardinalities 참여 순서대로의 카디널리티. 같은 엔티티가 반복 참여해도 위치로 구분한다
     * @return PK·UNIQUE 구성. ONE이 없으면 모든 참여자가 PK이고 UNIQUE는 없다
     */
    public static JunctionKeyLayout fromCardinalities(List<Cardinality> cardinalities) {
        int excluded = cardinalities.lastIndexOf(Cardinality.ONE);

        List<List<Integer>> uniqueKeys = new ArrayList<>();
        for (int one = 0; one < cardinalities.size(); one++) {
            if (one != excluded && cardinalities.get(one) == Cardinality.ONE) {
                uniqueKeys.add(indexesExcept(cardinalities.size(), one));
            }
        }

        return new JunctionKeyLayout(indexesExcept(cardinalities.size(), excluded), uniqueKeys);
    }

    /**
     * 0부터 size-1까지의 위치 중 하나를 뺀 목록을 만든다.
     *
     * @param size 참여자 수
     * @param excluded 뺄 위치. 범위 밖(예: -1)이면 아무것도 빼지 않는다
     * @return 위치 목록
     */
    private static List<Integer> indexesExcept(int size, int excluded) {
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (i != excluded) {
                indexes.add(i);
            }
        }
        return indexes;
    }
}
