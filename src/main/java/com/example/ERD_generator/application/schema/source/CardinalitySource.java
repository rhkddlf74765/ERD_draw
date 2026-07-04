package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.common.type.Cardinality;

/**
 * Relationship participant source에서 사용하는 카디널리티 분류값이다.
 * <p>
 * 도메인 enum을 외부 source에 직접 노출하지 않으면서 문자열보다 안전한 타입으로 관계 차수를 전달하기 위해 존재한다.
 */
public enum CardinalitySource {
    ONE,
    MANY;

    public static CardinalitySource from(Cardinality cardinality) {
        return switch (cardinality) {
            case ONE -> ONE;
            case MANY -> MANY;
        };
    }
}
