package com.example.ERD_generator.exception;

import lombok.Getter;

/**
 * 관계에 참여하는 엔티티에 기본 키(PK)가 없어 관계를 테이블로 바꿀 수 없을 때 던진다.
 * 관계형 모델에서는 참여 엔티티의 PK를 외래 키로 가져와야 하므로 PK가 없으면 변환할 수 없다.
 * 사용자가 PK를 붙이지 않은 입력 오류이므로 400(R001)으로 응답하고, 메시지에는 어느 엔티티인지와 고치는 방법을 담는다.
 */
@Getter
public class MissingPrimaryKeyException extends BusinessException {

    private final String entityName;

    /**
     * PK가 없는 엔티티 이름으로 예외를 만든다.
     *
     * @param entityName PK가 없는 엔티티(테이블) 이름
     */
    public MissingPrimaryKeyException(String entityName) {
        super("엔티티 '" + entityName + "'에 기본 키(PK)가 없어 관계를 테이블로 만들 수 없습니다. 속성 하나에 PK를 붙여 주세요.",
                ErrorCode.MISSING_PRIMARY_KEY);
        this.entityName = entityName;
    }
}
