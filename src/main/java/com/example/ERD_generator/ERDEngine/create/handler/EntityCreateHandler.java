package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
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
    private final SchemaElementRepository schemaElementRepository;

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
     * 엔티티와 관계는 관계형 모델에서 테이블 이름이 될 수 있으므로, 같은 이름의 관계가 있어도 만들지 않는다.
     *
     * @param command 엔티티 생성 command
     * @return 저장된 EntityType
     * @throws BusinessException 같은 작업 공간에 이름이 같은 엔티티나 관계가 있는 경우
     */
    public SchemaElement create(CreateSchemaCommand.CreateEntityCommand command) {
        String name = command.parsedDTO().getName();
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        if (schemaElementRepository.existsEntityOrRelationshipName(name, workspaceId)) {
            throw new BusinessException(
                    "entity or relationship named " + name + " already exists",
                    ErrorCode.DUPLICATE_ENTITYTYPE_NAME
            );
        }

        return entityTypeRepository.save(new EntityType(name, workspaceId));
    }
}
