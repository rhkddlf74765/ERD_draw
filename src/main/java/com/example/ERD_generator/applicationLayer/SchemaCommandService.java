package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.LineCommandRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SchemaCommandService {

    private final ErdEngine erdEngine;
    private final WorkSpaceLineEditor workSpaceLineEditor;
    private final WorkSpaceLineQueryService workSpaceLineQueryService;

    @Transactional
    @MeasureExecutionTime
    public SchemaCommandResult createLine(Long workspaceId, LineCommandRequest request, ParsedDTO parsedDTO) {
        WorkSpaceLine currentLine = resolveLine(workspaceId, request);
        String content = trim(request.content());
        int indent = request.indent() == null ? currentLine.getIndent() : request.indent();

        if (content.equals(trim(currentLine.getContent()))) {
            WorkSpaceLine insertedLine = workSpaceLineEditor.insertEmptySlotAfter(workspaceId, currentLine);
            return new SchemaCommandResult(
                    "line slot inserted",
                    List.of(),
                    List.of(insertedLine.getLineId()),
                    List.of(),
                    List.of(),
                    List.of(),
                    false,
                    false
            );
        }

        if (parsedDTO == null) {
            throw new IllegalArgumentException("parsed dto is required");
        }

        SchemaElement element;
        Long previousElementId = currentLine.getSchemaElement() == null ? null : currentLine.getSchemaElement().getId();
        boolean isBlankLine = currentLine.getSchemaElement() == null || currentLine.getElementType() == EntryType.EMPTY_SLOT;
        List<String> changedLineIds;

        if (isBlankLine) {
            workSpaceLineEditor.saveLineContent(currentLine, content, indent);
            element = erdEngine.add(workspaceId, parsedDTO, currentLine);
            WorkSpaceLine insertedLine = workSpaceLineEditor.insertEmptySlotAfter(workspaceId, currentLine);
            changedLineIds = List.of(currentLine.getLineId(), insertedLine.getLineId());
        } else {
            element = erdEngine.update(workspaceId, parsedDTO, currentLine);
            workSpaceLineEditor.saveLineContent(currentLine, content, indent);
            changedLineIds = List.of(currentLine.getLineId());
        }

        workSpaceLineEditor.attachSchemaElement(currentLine, element, parsedDTO.getEntryType());
        List<Long> removedElementIds = List.of();
        if (!isBlankLine && previousElementId != null && !previousElementId.equals(element.getId())) {
            removedElementIds = List.of(previousElementId);
        }

        return new SchemaCommandResult(
                isBlankLine ? "line created and next line is inserted" : "line updated",
                List.of(),
                changedLineIds,
                List.of(),
                List.of(element.getId()),
                removedElementIds,
                true,
                false
        );
    }

    @Transactional
    @MeasureExecutionTime
    public SchemaCommandResult deleteLine(Long workspaceId, String lineId, Integer lineNumber) {
        WorkSpaceLine line = lineId != null && !lineId.isBlank()
                ? workSpaceLineQueryService.findLineById(workspaceId, lineId)
                : workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, requireLineNumber(lineNumber));

        if (line.getSchemaElement() != null && line.getElementType() != EntryType.EMPTY_SLOT) {
            Long rootElementId = line.getSchemaElement().getId();
            Set<Long> affectedElementIds = erdEngine.collectAffectedElementIds(rootElementId);
            List<WorkSpaceLine> affectedLines = workSpaceLineQueryService.findLinesByElementIds(workspaceId, affectedElementIds);
            List<Integer> removedLineNumbers = affectedLines.stream()
                    .map(affectedLine -> workSpaceLineQueryService.resolveDisplayLineNumber(workspaceId, affectedLine.getLineId()))
                    .sorted()
                    .toList();
            List<String> removedLineIds = affectedLines.stream()
                    .map(WorkSpaceLine::getLineId)
                    .toList();

            affectedLines.forEach(workSpaceLineEditor::deleteLine);
            erdEngine.deleteByElementId(rootElementId);

            return new SchemaCommandResult(
                    "line deleted",
                    removedLineNumbers,
                    List.of(),
                    removedLineIds,
                    List.of(),
                    affectedElementIds.stream().sorted().toList(),
                    true,
                    false
            );
        }

        int removedLineNumber = workSpaceLineQueryService.resolveDisplayLineNumber(workspaceId, line.getLineId());
        workSpaceLineEditor.deleteLine(line);
        return new SchemaCommandResult(
                "line deleted",
                List.of(removedLineNumber),
                List.of(),
                List.of(line.getLineId()),
                List.of(),
                List.of(),
                true,
                false
        );
    }

    private WorkSpaceLine resolveLine(Long workspaceId, LineCommandRequest request) {
        if (request.lineId() != null && !request.lineId().isBlank()) {
            return workSpaceLineQueryService.findLineById(workspaceId, request.lineId());
        }
        return workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, requireLineNumber(request.lineNumber()));
    }

    private int requireLineNumber(Integer lineNumber) {
        if (lineNumber == null || lineNumber < 0) {
            throw new IllegalArgumentException("line number is invalid");
        }
        return lineNumber;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
