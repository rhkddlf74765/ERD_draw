package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * EntityType 수정 정책을 담당하는 handler다.
 */
public class EntityUpdateHandler implements SchemaElementUpdateHandler<EntityType> {

    private final SchemaElementConverter<SchemaElement, SchemaElementSource> sourceMapper;

    @Override
    /**
     * EntityType 수정 방식을 결정하고 수행한다.
     * 현재 정책은 replace이며, 이후 이름 변경만 in-place update로 바꿀 수 있다.
     */
    public SchemaUpdateResult update(EntityType existing, UpdateSchemaCommand command) {
        if (!(command instanceof UpdateSchemaCommand.UpdateEntityCommand entityCommand)) {
            throw new IllegalArgumentException("Type mismatch");
        }

        existing.setName(entityCommand.parsedDTO().getName());

        return new SchemaUpdateResult(
                false,
                List.of(),
                existing.getId(),
                sourceMapper.convert(existing)
        );
    }
}
