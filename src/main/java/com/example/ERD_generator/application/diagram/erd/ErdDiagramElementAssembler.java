package com.example.ERD_generator.application.diagram.erd;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.diagram.domain.DiagramElementSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SchemaElement 정보를 다이어그램 입력 source로 간접 전달하는 adapter이다.
 * <p>
 * 상위 다이어그램 비즈니스 로직이 SchemaElement의 필드를 직접 탐색하지 않도록 변환 경계를 제공하며,
 * 실제 node/edge 생성은 다이어그램 유스케이스가 builder를 호출해 수행하도록 하기 위해 존재한다.
 */
@Component
@RequiredArgsConstructor
public class ErdDiagramElementAssembler implements ErdDiagramElementPort {

    private final SchemaElementConverter<SchemaElement, DiagramElementSource> diagramSourceMapper;

    /**
     * SchemaElement를 다이어그램 계층이 이해할 수 있는 DiagramElementSource로 변환한다.
     */
    @Override
    public DiagramElementSource toDiagramSource(SchemaElement element) {
        return diagramSourceMapper.convert(element);
    }
}
