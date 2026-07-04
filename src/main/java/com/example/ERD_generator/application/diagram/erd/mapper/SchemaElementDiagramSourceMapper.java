package com.example.ERD_generator.application.diagram.erd.mapper;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import com.example.ERD_generator.diagram.domain.DiagramElementSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SchemaElement를 다이어그램 생성용 DiagramElementSource로 변환하는 mapper이다.
 * <p>
 * 공용 source projection 변환과 diagram source 변환을 내부 컴포넌트에 위임하고,
 * 외부에는 {@code SchemaElement -> DiagramElementSource} 변환 경계만 노출하기 위해 존재한다.
 */
@Component
@RequiredArgsConstructor
public class SchemaElementDiagramSourceMapper implements SchemaElementConverter<SchemaElement, DiagramElementSource> {

    private final SchemaElementConverter<SchemaElement, SchemaElementSource> schemaElementSourceMapper;
    private final BaseConverter<SchemaElementSource, DiagramElementSource> schemaSourceToDiagramSourceMapper;

    /**
     * SchemaElement를 공용 source projection으로 변환한 뒤 다이어그램 전용 source로 변환한다.
     */
    @Override
    public DiagramElementSource convert(SchemaElement source) {
        SchemaElementSource schemaSource = schemaElementSourceMapper.convert(source);
        return schemaSourceToDiagramSourceMapper.convert(schemaSource);
    }
}
