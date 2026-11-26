package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;

/**
 * 속성 하나를 관계형 컬럼으로 바꾸기 위한 입력이다.
 *
 * @param ownerTableName 컬럼이 들어갈 테이블 이름
 * @param attribute 변환할 속성
 * @param workspaceId 작업 공간 id
 * @param columnNamePrefix 컬럼 이름 앞에 붙일 이름. 붙이지 않으면 null이다.
 *                         1:N, 1:1 관계의 속성은 엔티티 테이블로 옮겨지므로 관계 이름을 붙여 엔티티 자신의 컬럼과 구분한다
 */
public record AttributeConversionInput(
        String ownerTableName,
        Attribute attribute,
        Long workspaceId,
        String columnNamePrefix
) {

    /**
     * 컬럼 이름 앞에 아무것도 붙이지 않는 입력을 만든다. 엔티티의 속성과 연결 테이블로 가는 관계 속성이 해당한다.
     *
     * @param ownerTableName 컬럼이 들어갈 테이블 이름
     * @param attribute 변환할 속성
     * @param workspaceId 작업 공간 id
     */
    public AttributeConversionInput(String ownerTableName, Attribute attribute, Long workspaceId) {
        this(ownerTableName, attribute, workspaceId, null);
    }

    /**
     * 속성 이름에 앞부분을 붙인 컬럼 이름을 만든다.
     *
     * @param attributeName 속성 이름
     * @return 앞부분이 없으면 속성 이름, 있으면 {@code 앞부분.속성이름}
     */
    public String columnNameOf(String attributeName) {
        if (columnNamePrefix == null) {
            return attributeName;
        }
        return columnNamePrefix + "." + attributeName;
    }
}
