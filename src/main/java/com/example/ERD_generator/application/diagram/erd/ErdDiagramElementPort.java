package com.example.ERD_generator.application.diagram.erd;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.diagram.domain.DiagramElementSource;

/**
 * ERD 요소를 다이어그램 입력 source로 변환하는 application 계층 포트이다.
 * <p>
 * 다이어그램 생성/수정/삭제 유스케이스가 SchemaElement의 내부 구조를 직접 읽지 않고,
 * 다이어그램 계층에 전달할 정보만 받을 수 있게 하기 위해 존재한다.
 */
public interface ErdDiagramElementPort {

    /**
     * 단일 SchemaElement에서 다이어그램 생성에 필요한 입력 source만 추출한다.
     */
    DiagramElementSource toDiagramSource(SchemaElement element);
}
