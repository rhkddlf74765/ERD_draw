package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * RelationshipType 수정 정책을 담당하는 handler다.
 */
public class RelationshipUpdateHandler implements SchemaElementUpdateHandler<RelationshipType> {

    private final SchemaElementReader schemaElementReader;
    private final SchemaElementConverter<SchemaElement, SchemaElementSource> sourceMapper;
    private final SchemaElementRepository schemaElementRepository;

    @Override
    /**
     * 관계의 이름과 참여자를 제자리에서 바꾼다.
     * 관계는 연결 테이블 이름이 될 수 있으므로, 새 이름이 다른 엔티티·관계와 겹치면 바꾸지 않는다.
     *
     * @param existing 수정할 관계
     * @param command 관계 수정 command
     * @return 제자리 수정 결과
     * @throws IllegalArgumentException command 종류가 관계가 아닌 경우
     * @throws BusinessException 새 이름이 같은 작업 공간의 다른 엔티티나 관계와 겹치는 경우 (409)
     */
    public SchemaUpdateResult update(RelationshipType existing, UpdateSchemaCommand command) {
        if (!(command instanceof UpdateSchemaCommand.UpdateRelationshipCommand relationshipCommand)) {
            throw new IllegalArgumentException("Type mismatch");
        }

        String newName = relationshipCommand.parsedDTO().getName();
        requireAvailableName(existing, newName);
        existing.setName(newName);
        existing.setParticipants(relationshipCommand.parsedDTO().getParticipantDTOS().stream()
                .map(dto -> createParticipant(dto, existing.getWorkspaceId()))
                .toList());

        return new SchemaUpdateResult(
                false,
                List.of(),
                existing.getId(),
                sourceMapper.convert(existing)
        );
    }

    /**
     * 참여자 DTO의 entityName을 관계와 같은 작업 공간의 EntityType으로 해석해 관계 참여자를 만든다.
     *
     * @param dto         파싱한 참여자
     * @param workspaceId 관계가 속한 작업 공간 id
     * @return 관계 참여자
     * @throws IllegalArgumentException 그 작업 공간에 이름이 같은 엔티티가 없는 경우
     */
    private RelationshipParticipant createParticipant(ParsedParticipantDTO dto, Long workspaceId) {
        EntityType entity = schemaElementReader.getEntityByName(dto.getEntityName(), workspaceId);

        return new RelationshipParticipant(
                dto.getCardi(),
                entity,
                dto.getParticipation()
        );
    }

    /**
     * 이름이 바뀔 때만 새 이름이 비어 있는지 확인한다. 이름이 같으면 자기 자신이므로 검사하지 않는다.
     *
     * @param existing 수정할 관계
     * @param newName 새 이름
     * @throws BusinessException 새 이름이 다른 엔티티나 관계와 겹치는 경우
     */
    private void requireAvailableName(RelationshipType existing, String newName) {
        if (existing.getName().equals(newName)) {
            return;
        }
        if (schemaElementRepository.existsEntityOrRelationshipName(newName, existing.getWorkspaceId())) {
            throw new BusinessException(
                    "entity or relationship named " + newName + " already exists",
                    ErrorCode.DUPLICATE_RELATIONSHIPTYPE_NAME
            );
        }
    }
}
