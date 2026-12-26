package com.example.ERD_generator.ERDEngine.update.support;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.cascade.CascadeTargetResolver;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.create.SchemaElementCreator;
import com.example.ERD_generator.ERDEngine.delete.SchemaElementDeleter;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement를 삭제 후 재생성하는 공통 replace 정책을 수행한다.
 * 타입별 update handler가 replace를 선택할 때 중복 로직을 갖지 않도록 분리한다.
 */
public class SchemaElementReplaceExecutor {

    private final CascadeTargetResolver cascadeTargetResolver;
    private final SchemaElementDeleter deleter;
    private final SchemaElementCreator creator;

    /**
     * 기존 element를 삭제하고 ParsedDTO 기반으로 새 element를 생성한 뒤 update 결과를 반환한다.
     */
    public SchemaMutationResult.SchemaUpdateResult replace(
            SchemaElement existing,
            ParsedDTO parsedDTO,
            Long ownerElementId
    ) {
        List<Long> removedElementIds = cascadeTargetResolver.resolve(existing.getId(), existing.getWorkspaceId());

        deleter.deleteAllInOrder(removedElementIds, existing.getWorkspaceId());
        SchemaMutationResult.SchemaCreateResult createResult = creator.create(
                createCommand(parsedDTO, ownerElementId, existing.getWorkspaceId())
        );

        return new SchemaMutationResult.SchemaUpdateResult(
                true,
                removedElementIds,
                createResult.createdElementId(),
                createResult.createdElement()
        );
    }

    /**
     * ParsedDTO 타입에 맞는 생성 command를 만든다.
     * 다시 만드는 요소는 지운 요소와 같은 작업 공간에 둔다.
     *
     * @param parsedDTO      파싱한 줄
     * @param ownerElementId 속성이 붙을 엔티티나 관계의 id. 속성이 아니면 null
     * @param workspaceId    지운 요소가 속했던 작업 공간 id
     * @return 타입별 생성 command
     * @throws IllegalArgumentException 생성할 수 없는 줄 종류인 경우
     */
    private CreateSchemaCommand createCommand(ParsedDTO parsedDTO, Long ownerElementId, Long workspaceId) {
        return switch (parsedDTO.getEntryType()) {
            case ENTITY -> new CreateSchemaCommand.CreateEntityCommand(
                    (ParsedEntityDTO) parsedDTO,
                    workspaceId
            );
            case RELATIONSHIP -> new CreateSchemaCommand.CreateRelationshipCommand(
                    (ParsedRelationshipDTO) parsedDTO,
                    workspaceId
            );
            case ATTRIBUTE -> new CreateSchemaCommand.CreateAttributeCommand(
                    (ParsedAttributeDTO) parsedDTO,
                    ownerElementId,
                    workspaceId
            );
            default -> throw new IllegalArgumentException("Invalid EntryType: " + parsedDTO.getEntryType());
        };
    }
}
