package com.example.ERD_generator.application.schema.source;

import com.example.ERD_generator.common.type.Participation;

/**
 * Relationship participant source에서 사용하는 참여 제약 분류값이다.
 * <p>
 * 도메인 enum을 외부 source에 직접 노출하지 않으면서 문자열보다 안전한 타입으로 참여 제약을 전달하기 위해 존재한다.
 */
public enum ParticipationSource {
    TOTAL,
    PARTIAL;

    public static ParticipationSource from(Participation participation) {
        return switch (participation) {
            case TOTAL -> TOTAL;
            case PARTIAL -> PARTIAL;
        };
    }
}
