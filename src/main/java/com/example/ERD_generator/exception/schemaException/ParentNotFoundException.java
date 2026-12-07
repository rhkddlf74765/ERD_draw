package com.example.ERD_generator.exception.schemaException;

import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;

public class ParentNotFoundException extends BusinessException {

    /**
     * 오류 코드의 기본 메시지로 예외를 만든다.
     *
     * @param errorCode 오류 코드
     */
    public ParentNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }

    /**
     * 부모를 찾지 못한 자식 요소의 id를 메시지에 담아 예외를 만든다.
     *
     * @param childId 부모를 찾지 못한 자식 요소의 id
     */
    public ParentNotFoundException(Long childId) {
        super("No parent element found for child ID: " + childId, ErrorCode.PARENT_NOT_FOUND);
    }
}
