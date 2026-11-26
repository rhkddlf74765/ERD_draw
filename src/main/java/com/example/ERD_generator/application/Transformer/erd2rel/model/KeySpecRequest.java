package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.type.Participation;
import lombok.Builder;

import java.util.List;

@Builder
/*
  Key 생성 로직을 담은 값 객체
 */
public record KeySpecRequest(
        RelationMappingType mappingType,
        List<String> dominantTableNames,
        String subordinateTableName,
        /*
          키에 해당하는 column의 제약 조건 설정에 필요
         */
        Participation subordinateparti,
        /*
          사용자가 설정한 커스텀 Policy
         */
        KeyIdentifyingPolicy keyIdentifyingPolicy,
        /*
          명세를 만든 관계의 이름. FK 컬럼 이름에 쓴다
         */
        String relationshipName,
        /*
          연결 테이블의 PK·UNIQUE 구성. 연결 테이블이 아니면 null
         */
        JunctionKeyLayout junctionKeyLayout
) {
}
