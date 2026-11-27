package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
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
    private final SchemaElementRepository schemaElementRepository;

    @Override
    /**
     * 엔티티의 이름을 제자리에서 바꾼다.
     * 엔티티와 관계는 관계형 모델에서 테이블 이름이 될 수 있으므로, 새 이름이 다른 엔티티·관계와 겹치면 바꾸지 않는다.
     *
     * @param existing 수정할 엔티티
     * @param command 엔티티 수정 command
     * @return 제자리 수정 결과
     * @throws IllegalArgumentException command 종류가 엔티티가 아닌 경우
     * @throws BusinessException 새 이름이 같은 작업 공간의 다른 엔티티나 관계와 겹치는 경우 (409)
     */
    public SchemaUpdateResult update(EntityType existing, UpdateSchemaCommand command) {
        if (!(command instanceof UpdateSchemaCommand.UpdateEntityCommand entityCommand)) {
            throw new IllegalArgumentException("Type mismatch");
        }

        String newName = entityCommand.parsedDTO().getName();
        requireAvailableName(existing, newName);
        existing.setName(newName);

        return new SchemaUpdateResult(
                false,
                List.of(),
                existing.getId(),
                sourceMapper.convert(existing)
        );
    }

    /**
     * 이름이 바뀔 때만 새 이름이 비어 있는지 확인한다. 이름이 같으면 자기 자신이므로 검사하지 않는다.
     *
     * @param existing 수정할 엔티티
     * @param newName 새 이름
     * @throws BusinessException 새 이름이 다른 엔티티나 관계와 겹치는 경우
     */
    private void requireAvailableName(EntityType existing, String newName) {
        if (existing.getName().equals(newName)) {
            return;
        }
        if (schemaElementRepository.existsEntityOrRelationshipName(newName, existing.getWorkspaceId())) {
            throw new BusinessException(
                    "entity or relationship named " + newName + " already exists",
                    ErrorCode.DUPLICATE_ENTITYTYPE_NAME
            );
        }
    }
}
