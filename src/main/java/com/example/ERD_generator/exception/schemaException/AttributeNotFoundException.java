package com.example.ERD_generator.exception.schemaException;

import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;

public class AttributeNotFoundException extends BusinessException {

    // 상세 정보 없이 에러 코드만 사용하는 경우
    public AttributeNotFoundException(ErrorCode errorCode) {
      super(errorCode);
    }

    // 어떤 ID를 찾지 못했는지 상세 정보를 포함하는 경우 (추천)
    public AttributeNotFoundException(Long attrId) {
      super("Attribute ID: " + attrId, ErrorCode.ATTRIBUTE_NOT_FOUND);
    }

    // 이름을 통해 찾지 못할 경우
    public AttributeNotFoundException(String attrName) {
        super("Attribute Name: " + attrName, ErrorCode.ATTRIBUTE_NOT_FOUND);
    }

}
