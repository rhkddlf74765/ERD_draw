package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * RelationshipType 생성 책임을 담당하는 handler다.
 */
public class RelationshipCreateHandler implements SchemaElementCreateHandler<CreateSchemaCommand.CreateRelationshipCommand> {

    private final SchemaElementReader schemaElementReader;
    private final RelationshipRepository relationshipRepository;
    private final SchemaElementRepository schemaElementRepository;

    @Override
    /**
     * Relationship DTO만 처리 대상으로 인정한다.
     */
    public boolean supports(CreateSchemaCommand command) {
        return command instanceof CreateSchemaCommand.CreateRelationshipCommand;
    }

    @Override
    /**
     * 참여자 DTO를 RelationshipParticipant로 변환한 뒤 RelationshipType을 생성하고 저장한다.
     * 관계는 연결 테이블 이름이 될 수 있으므로, 같은 이름의 엔티티가 있어도 만들지 않는다.
     *
     * @param command 관계 생성 command
     * @return 저장된 RelationshipType
     * @throws BusinessException 같은 작업 공간에 이름이 같은 엔티티나 관계가 있는 경우
     */
    public SchemaElement create(CreateSchemaCommand.CreateRelationshipCommand command) {
        String name = command.parsedDTO().getName();
        Long workspaceId = command.workspaceId();

        if (schemaElementRepository.existsEntityOrRelationshipName(name, workspaceId)) {
            throw new BusinessException(
                    "entity or relationship named " + name + " already exists",
                    ErrorCode.DUPLICATE_RELATIONSHIPTYPE_NAME
            );
        }

        List<RelationshipParticipant> participants = command.parsedDTO().getParticipantDTOS().stream()
                .map(dto -> createParticipant(dto, workspaceId))
                .toList();

        RelationshipType relationship = new RelationshipType(name, workspaceId);
        relationship.setParticipants(participants);
        relationship.updateMappingType();

        return relationshipRepository.save(relationship);
    }

    /**
     * 참여자 DTO의 entityName을 같은 작업 공간의 EntityType으로 해석해 관계 참여자를 만든다.
     *
     * @param dto         파싱한 참여자
     * @param workspaceId 관계를 만들 작업 공간 id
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
}
