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

    /**
     * 줄을 파싱해 새 스키마 요소를 만든다.
     * 요소는 사용자가 마지막으로 선택한 작업 공간이 아니라 줄이 속한 작업 공간에 저장한다.
     *
     * @param request 입력한 줄
     * @param line    요소와 연결할 줄
     * @return 생성 결과
     * @throws ParseException 줄을 파싱할 수 없는 경우
     */
    SchemaCreateResult add(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        ParsedDTO parsedDTO = parse(request);
        return (SchemaCreateResult) erdEngine.create(SchemaCommandFactory.create(
                parsedDTO,
                resolveOwnerElementId(parsedDTO, line),
                line.getWorkSpaceId()
        ));
    }

    /**
     * 줄을 다시 파싱해 연결된 스키마 요소를 고친다.
     * 요소는 사용자가 마지막으로 선택한 작업 공간이 아니라 줄이 속한 작업 공간에서 찾는다.
     *
     * @param request 고친 줄
     * @param line    요소와 연결된 줄
     * @return 수정 결과
     * @throws IllegalArgumentException 줄이 요소와 연결되어 있지 않은 경우
     * @throws ParseException 줄을 파싱할 수 없는 경우
     */
    SchemaUpdateResult update(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        if (line.getSchemaElementId() == null) {
            throw new IllegalArgumentException("line does not reference a schema element: " + line.getLineId());
        }

        ParsedDTO parsedDTO = parse(request);
        return (SchemaUpdateResult) erdEngine.update(SchemaCommandFactory.update(
                line.getSchemaElementId(),
                parsedDTO,
                resolveOwnerElementId(parsedDTO, line),
                line.getWorkSpaceId()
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

        List<Long> affectedElementIds = erdEngine.resolveCascadeTargetElementIds(rootElementId, workspaceId);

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

        erdEngine.deleteAllInOrder(schemaElementsToDelete, workspaceId);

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
