package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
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

    @Override
    /**
     * RelationshipType 수정 방식을 결정하고 수행한다.
     * 현재 정책은 replace이며, 이후 참여자 변경 여부에 따라 in-place update와 replace를 나눌 수 있다.
     */
    public SchemaUpdateResult update(RelationshipType existing, UpdateSchemaCommand command) {
        if (!(command instanceof UpdateSchemaCommand.UpdateRelationshipCommand relationshipCommand)) {
            throw new IllegalArgumentException("Type mismatch");
        }

        existing.setName(relationshipCommand.parsedDTO().getName());
        existing.setParticipants(relationshipCommand.parsedDTO().getParticipantDTOS().stream()
                .map(this::createParticipant)
                .toList());

        return new SchemaUpdateResult(
                false,
                List.of(),
                existing.getId(),
                sourceMapper.convert(existing)
        );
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
