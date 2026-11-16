package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.command.SchemaCommandFactory;
import static com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.parser.ParserRequest;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.workSpace.workSpaceLine.LineSchemaQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LineSchemaCommandFacade {

    private final SingleLineParser parser;
    private final ErdEngine erdEngine;
    private final LineSchemaQueryService lineSchemaQueryService;

    SchemaCreateResult add(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        ParsedDTO parsedDTO = parse(request);
        return (SchemaCreateResult) erdEngine.create(SchemaCommandFactory.create(parsedDTO, resolveOwnerElementId(parsedDTO, line)));
    }

    SchemaUpdateResult update(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        if (line.getSchemaElementId() == null) {
            throw new IllegalArgumentException("line does not reference a schema element: " + line.getLineId());
        }

        ParsedDTO parsedDTO = parse(request);
        return (SchemaUpdateResult) erdEngine.update(SchemaCommandFactory.update(
                line.getSchemaElementId(),
                parsedDTO,
                resolveOwnerElementId(parsedDTO, line)
        ));
    }

    List<String> findDeletedLineIdsForReplace(
            Long workspaceId,
            List<Long> removedElementIds,
            String retainedLineId
    ) {
        if (removedElementIds == null || removedElementIds.isEmpty()) {
            return List.of();
        }

        return lineSchemaQueryService.findLinesByElementIds(workspaceId, removedElementIds)
                .stream()
                .filter(line -> !line.getLineId().equals(retainedLineId))
                .sorted(WorkSpaceLine.SORT_KEY_DESC)
                .map(WorkSpaceLine::getLineId)
                .toList();
    }

    SchemaDeleteResult delete(Long workspaceId, WorkSpaceLine line) {
        if (line.isUnbound()) {
            throw new IllegalArgumentException("line does not reference a schema element: " + line.getLineId());
        }

        Long rootElementId = line.getSchemaElementId();

        List<Long> affectedElementIds = erdEngine.resolveCascadeTargetElementIds(rootElementId);

        List<WorkSpaceLine> affectedLines = lineSchemaQueryService.findLinesByElementIds(workspaceId, affectedElementIds)
                .stream()
                .sorted(WorkSpaceLine.SORT_KEY_DESC)
                .toList();

        List<String> removedLineIds = affectedLines.stream()
                .map(WorkSpaceLine::getLineId)
                .toList();

        List<Long> schemaElementsToDelete = affectedLines.stream()
                .map(WorkSpaceLine::getSchemaElementId)
                .toList();

        affectedLines.forEach(WorkSpaceLine::unbind);

        erdEngine.deleteAllInOrder(schemaElementsToDelete);

        return new SchemaDeleteResult(removedLineIds, schemaElementsToDelete);
    }

    private ParsedDTO parse(UpsertLineRequest request) throws ParseException {
        return parser.parse(new ParserRequest(request.content(), request.lineNumber()));
    }

    private Long resolveOwnerElementId(ParsedDTO parsedDTO, WorkSpaceLine line) {
        if (parsedDTO.getEntryType() != EntryType.ATTRIBUTE) {
            return null;
        }

        WorkSpaceLine ownerLine = lineSchemaQueryService.findParentCandidateBefore(line);
        if (ownerLine.getSchemaElementId() == null) {
            throw new IllegalArgumentException("Attribute owner line does not reference a schema element");
        }

        return ownerLine.getSchemaElementId();
    }
}
