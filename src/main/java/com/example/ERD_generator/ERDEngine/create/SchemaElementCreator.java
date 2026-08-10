package com.example.ERD_generator.ERDEngine.create;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.create.handler.SchemaElementCreateHandler;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaCreateResult;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement 생성 유스케이스를 조율한다.
 * 타입별 handler 선택과 생성 결과 DTO 조립을 담당한다.
 */
public class SchemaElementCreator {

    private final List<SchemaElementCreateHandler<? extends CreateSchemaCommand>> handlers;
    private final SchemaElementConverter<SchemaElement, SchemaElementSource> sourceMapper;

    /**
     * command를 처리할 수 있는 handler를 찾아 SchemaElement를 생성한다.
     */
    public SchemaCreateResult create(CreateSchemaCommand command) {
        SchemaElementCreateHandler handler = handlers.stream()
                .filter(candidate -> candidate.supports(command))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported create command"));

        SchemaElement created = handler.create(command);

        return new SchemaCreateResult(
                created.getId(),
                sourceMapper.convert(created)
        );
    }
}
