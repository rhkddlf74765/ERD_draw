package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * EntityType 생성 책임을 담당하는 handler다.
 */
public class EntityCreateHandler implements SchemaElementCreateHandler<CreateSchemaCommand.CreateEntityCommand> {

    private final EntityTypeRepository entityTypeRepository;

    @Override
    /**
     * Entity DTO만 처리 대상으로 인정한다.
     */
    public boolean supports(CreateSchemaCommand command) {
        return command instanceof CreateSchemaCommand.CreateEntityCommand;
    }

    @Override
    /**
     * EntityType을 생성하고 저장한다.
     */
    public SchemaElement create(CreateSchemaCommand.CreateEntityCommand command) {
        String name = command.parsedDTO().getName();
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        if (entityTypeRepository.findByNameAndWorkspaceId(name, workspaceId).isPresent()) {
            throw new BusinessException(
                    "EntityType with name " + name + " already exists",
                    ErrorCode.DUPLICATE_ENTITYTYPE_NAME
            );
        }

        return entityTypeRepository.save(new EntityType(name, workspaceId));
    }
}
