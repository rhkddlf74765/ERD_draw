package com.example.ERD_generator.application;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.application.dto.requestDTO.LineCommandRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.diagram.DiagramData;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.WorkSpaceLine;
import com.example.ERD_generator.user.WorkSpaceLineService;
import com.example.ERD_generator.visualizer.ErdDiagramService;
import java.text.ParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SchemaCommandService {

    private final SingleLineParser singleLineParser;
    private final ErdEngine erdEngine;
    private final ErdDiagramService erdDiagramService;
    private final WorkSpaceLineService workSpaceLineService;
    private final RelationshipRepository relationshipRepository;

    @Transactional
    public DiagramCommandResponse createLine(Long workspaceId, LineCommandRequest request) throws ParseException {
        int lineNumber = requireLineNumber(request.lineNumber());
        String content = requireContent(request.content());

        // 전달받은 line number에 해당하는 데이터가 존재하는지 확인
        WorkSpaceLine existingLine = workSpaceLineService.findLine(workspaceId, lineNumber).orElse(null);

        /**
         * 전달받은 line number에 데이터가 존재하고 content가 동일하다면
         * 바로 아랫줄에 빈 입력창을 생성하며 뒷 입력들의 linenumber를 1씩 뒤로 미뤄준다
         */
        if (existingLine != null && content.equals(trim(existingLine.getContent()))) {
            workSpaceLineService.insertEmptySlot(workspaceId, lineNumber + 1);
            return buildResponse("line slot inserted", workspaceId, normalizeDisplayMode(request.displayMode()), List.of());
        }

        ParsedDTO parsedDTO = parse(content, lineNumber);
        SchemaElement element;

        /**
         * 라인이 존재하지 않거나 내용물이 비어있다면 객체를 추가해준다.
         */
        if (existingLine == null || existingLine.getSchemaElement() == null || existingLine.getElementType() == EntryType.EMPTY_SLOT) {
            workSpaceLineService.saveLineContent(workspaceId, lineNumber, content, 0);
            element = erdEngine.add(parsedDTO);
        } else {
            element = erdEngine.update(parsedDTO, lineNumber);
            workSpaceLineService.saveLineContent(workspaceId, lineNumber, content, existingLine.getIndent());
        }

        workSpaceLineService.attachSchemaElement(workspaceId, lineNumber, element, parsedDTO.getEntryType());
        return buildResponse(existingLine == null ? "line created" : "line updated", workspaceId, normalizeDisplayMode(request.displayMode()), List.of());
    }

    @Transactional
    public DiagramCommandResponse updateLine(Long workspaceId, int lineNumber, LineCommandRequest request) throws ParseException {
        return createLine(workspaceId, new LineCommandRequest(lineNumber, request.content(), request.displayMode()));
    }

    @Transactional
    public DiagramCommandResponse deleteLine(Long workspaceId, int lineNumber, DisplayMode displayMode) {
        List<Integer> removedLineNumbers = deleteLineInternal(workspaceId, lineNumber);
        return buildResponse("line deleted", workspaceId, normalizeDisplayMode(displayMode), removedLineNumbers);
    }

    @Transactional
    public DiagramCommandResponse insertLineSlot(Long workspaceId, int lineNumber, DisplayMode displayMode) {
        workSpaceLineService.insertEmptySlot(workspaceId, lineNumber + 1);
        return buildResponse("line slot inserted", workspaceId, normalizeDisplayMode(displayMode), List.of());
    }

    private List<Integer> deleteLineInternal(Long workspaceId, int lineNumber) {
        WorkSpaceLine line = workSpaceLineService.findLine(workspaceId, lineNumber)
                .orElseThrow(() -> new IllegalArgumentException("line not found: " + lineNumber));

        Set<Integer> removedLineNumbers = new HashSet<>();
        removedLineNumbers.add(lineNumber);

        if (line.getSchemaElement() != null && line.getElementType() != EntryType.EMPTY_SLOT) {
            Long rootElementId = line.getSchemaElement().getId();
            Set<Long> affectedElementIds = collectAffectedElementIds(line.getSchemaElement());
            List<Integer> affectedLineNumbers = workSpaceLineService.findLineNumbersByElementIds(workspaceId, affectedElementIds);
            workSpaceLineService.clearBindingsForLineNumbers(workspaceId, affectedLineNumbers);
            erdEngine.deleteByElementId(rootElementId);
            workSpaceLineService.deleteLinesAndShift(workspaceId, affectedLineNumbers);
            removedLineNumbers.addAll(affectedLineNumbers);
        } else {
            workSpaceLineService.deleteLineAndShift(workspaceId, lineNumber);
        }

        return removedLineNumbers.stream().sorted().toList();
    }

    private Set<Long> collectAffectedElementIds(SchemaElement schemaElement) {
        Set<Long> affectedIds = new HashSet<>();
        collectAffectedElementIds(schemaElement, affectedIds);
        return affectedIds;
    }

    private void collectAffectedElementIds(SchemaElement schemaElement, Set<Long> affectedIds) {
        if (schemaElement == null || schemaElement.getId() == null || !affectedIds.add(schemaElement.getId())) {
            return;
        }

        if (schemaElement instanceof EntityType entityType) {
            entityType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            relationshipRepository.findAllByEntityId(entityType.getId())
                    .forEach(relationship -> collectAffectedElementIds(relationship, affectedIds));
            return;
        }

        if (schemaElement instanceof RelationshipType relationshipType) {
            relationshipType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            return;
        }

        if (schemaElement instanceof Attribute attribute) {
            attribute.getChildAttributes().forEach(child -> collectAffectedElementIds(child, affectedIds));
        }
    }

    private ParsedDTO parse(String content, int lineNumber) throws ParseException {
        return singleLineParser.parse(content.trim(), lineNumber);
    }

    /**
     * 전달받은 content에 대해서 검사
     * @param content
     * @return
     */
    private String requireContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content is blank");
        }
        return content.trim();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private DiagramCommandResponse buildResponse(String message, Long workspaceId, DisplayMode displayMode, List<Integer> removedLineNumbers) {
        DiagramData diagramData = erdDiagramService.buildAndStore(workspaceId, displayMode);
        return new DiagramCommandResponse(
                message,
                diagramData,
                List.of(),
                List.of(),
                workSpaceLineService.getLineStates(workspaceId),
                workSpaceLineService.getSnapshots(workspaceId),
                removedLineNumbers
        );
    }

    private DisplayMode normalizeDisplayMode(DisplayMode displayMode) {
        return displayMode == null ? DisplayMode.RELATIONAL_ONLY : displayMode;
    }

    /**
     * 전달받은 line number에 대해서 검사
     * @param lineNumber
     * @return
     */
    private int requireLineNumber(Integer lineNumber) {
        if (lineNumber == null || lineNumber < 0) {
            throw new IllegalArgumentException("line number is invalid");
        }
        return lineNumber;
    }
}
