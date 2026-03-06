package com.example.ERD_generator.exception.schemaException;

import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;

public class ParentNotFoundException extends BusinessException {

    // 1. 기본 생성자: 에러 코드만 사용
    public ParentNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }

    // 2. 상세 정보 포함 생성자: 어떤 ID의 부모를 찾지 못했는지 명시 (추천)
    public ParentNotFoundException(Long childId) {
        super("Child ID: " + childId + " 에 연결된 부모 요소를 찾을 수 없습니다.", ErrorCode.PARENT_NOT_FOUND);
    }
}
