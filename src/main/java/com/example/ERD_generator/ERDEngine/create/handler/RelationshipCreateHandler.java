package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.security.SecurityUtil;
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
     */
    public SchemaElement create(CreateSchemaCommand.CreateRelationshipCommand command) {
        String name = command.parsedDTO().getName();
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        if (relationshipRepository.findbyNameAndWorkspaceId(name, workspaceId) != null) {
            throw new BusinessException(
                    "relationship name duplicated",
                    ErrorCode.DUPLICATE_RELATIONSHIPTYPE_NAME
            );
        }

        List<RelationshipParticipant> participants = command.parsedDTO().getParticipantDTOS().stream()
                .map(this::createParticipant)
                .toList();

        RelationshipType relationship = new RelationshipType(name, workspaceId);
        relationship.setParticipants(participants);
        relationship.updateMappingType();

        return relationshipRepository.save(relationship);
    }

    /**
     * 참여자 DTO의 entityName을 실제 EntityType으로 해석해 관계 참여자를 만든다.
     */
    private RelationshipParticipant createParticipant(ParsedParticipantDTO dto) {
        EntityType entity = schemaElementReader.getEntityByName(dto.getEntityName());

        return new RelationshipParticipant(
                dto.getCardi(),
                entity,
                dto.getParticipation()
        );
    }
}
