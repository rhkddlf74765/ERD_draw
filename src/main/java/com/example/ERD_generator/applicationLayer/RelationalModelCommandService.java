package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalCleanupService;
import com.example.ERD_generator.user.workSpace.WorkSpaceService;
import com.example.ERD_generator.diagram.RelationalDiagramService;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalModelCommandService {

    private final SchemaElementRepository schemaElementRepository;
    private final SchemaTableRepository schemaTableRepository;
    private final EtoRTransformer etoRTransformer;
    private final RelationalCleanupService relationalCleanupService;
    private final RelationalDiagramService relationalDiagramService;
    private final WorkSpaceService workSpaceService;

    @Transactional
    public DiagramCommandResponse drawRelationalModel(Long workspaceId) {
        relationalCleanupService.clearWorkspaceRelationalModel(workspaceId);

        List<SchemaElement> rootElements = schemaElementRepository.findAllByWorkspaceId(workspaceId).stream()
                .filter(schemaElement -> schemaElement instanceof EntityType || schemaElement instanceof RelationshipType)
                .sorted(Comparator.comparingInt(schemaElement -> schemaElement instanceof EntityType ? 0 : 1))
                .toList();

        for (SchemaElement rootElement : rootElements) {
            etoRTransformer.transform(rootElement);
        }

        List<SchemaTable> tables = schemaTableRepository.findAllByWorkspaceId(workspaceId);
        DiagramData relationalDiagram = relationalDiagramService.buildAndStore(workspaceId, tables);

        return new DiagramCommandResponse(
                "relational model drawn",
                null,
                false,
                List.of(),
                relationalDiagram,
                null,
                List.of(),
                List.of(),
                workSpaceService.getLineStates(workspaceId),
                workSpaceService.getLineMappings(workspaceId),
                List.of(),
                List.of(),
                false
        );
    }
}
