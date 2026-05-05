package com.example.ERD_generator.user;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.security.SecurityUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkSpaceLineService {

    private static final List<EntryType> PARENT_TYPES = List.of(EntryType.ENTITY, EntryType.RELATIONSHIP);
    private static final int TEMPORARY_LINE_OFFSET = 1_000_000;

    private final WorkSpaceLineRepository workSpaceLineRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final SchemaElementRepository schemaElementRepository;

    public Optional<WorkSpaceLine> findLine(Long workspaceId, int lineNumber) {
        return workSpaceLineRepository.findByWorkSpaceIdAndLineNumber(workspaceId, lineNumber);
    }

    public Optional<WorkSpaceLine> findCurrentLine(int lineNumber) {
        return findLine(SecurityUtil.getCurrentWorkspaceId(), lineNumber);
    }

    public WorkSpaceLine getRequiredLine(Long workspaceId, int lineNumber) {
        return findLine(workspaceId, lineNumber)
                .orElseThrow(() -> new IllegalArgumentException("line not found: " + lineNumber));
    }

    public Long resolveElementId(int lineNumber) {
        WorkSpaceLine line = getRequiredLine(SecurityUtil.getCurrentWorkspaceId(), lineNumber);
        if (line.getSchemaElement() == null) {
            throw new IllegalArgumentException("line does not reference a schema element: " + lineNumber);
        }
        return line.getSchemaElement().getId();
    }

    public Long findParentElementId(int lineNumber) {
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();
        return workSpaceLineRepository.findParentCandidates(workspaceId, lineNumber, PARENT_TYPES).stream()
                .filter(candidate -> candidate.getSchemaElement() != null)
                .map(candidate -> candidate.getSchemaElement().getId())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("parent line not found before line " + lineNumber));
    }

    /**
     * 사용자가 입력한 쿼리를 저장한다.
     * @param workspaceId
     * @param lineNumber
     * @param content
     * @param indent
     * @return
     */
    @Transactional
    public WorkSpaceLine saveLineContent(Long workspaceId, int lineNumber, String content, int indent) {
        WorkSpaceLine line = findLine(workspaceId, lineNumber).orElse(null);
        if (line == null) {
            line = new WorkSpaceLine(lineNumber, content, indent);
            line.setWorkSpace(workSpaceRepository.getReferenceById(workspaceId));
        } else {
            line.setContent(content);
            line.setIndent(indent);
        }
        return workSpaceLineRepository.save(line);
    }

    @Transactional
    public void attachSchemaElement(Long workspaceId, int lineNumber, SchemaElement schemaElement, EntryType entryType) {
        WorkSpaceLine line = getRequiredLine(workspaceId, lineNumber);
        line.setSchemaElement(schemaElement);
        line.setElementType(entryType);
    }

    @Transactional
    public void clearElementBinding(Long workspaceId, int lineNumber) {
        WorkSpaceLine line = getRequiredLine(workspaceId, lineNumber);
        line.setSchemaElement(null);
        line.setElementType(EntryType.EMPTY_SLOT);
    }

    @Transactional
    public void clearAllElementBindings(Long workspaceId) {
        workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId)
                .forEach(line -> {
                    line.setSchemaElement(null);
                    line.setElementType(EntryType.EMPTY_SLOT);
                });
    }

    /**
     * 빈 줄 추가
     * <p>뒤에 있던 라인들의 line number를 1씩 뒤로 미룬 후 빈 줄 추가하여 삽입
     * @param workspaceId
     * @param lineNumber
     */
    @Transactional
    public void insertEmptySlot(Long workspaceId, int lineNumber) {
        shiftLineNumbers(workspaceId, lineNumber, 1);
        WorkSpaceLine newLine = new WorkSpaceLine(lineNumber, "", 0);
        newLine.setWorkSpace(workSpaceRepository.getReferenceById(workspaceId));
        workSpaceLineRepository.save(newLine);
    }

    @Transactional
    public void deleteLineAndShift(Long workspaceId, int lineNumber) {
        clearElementBinding(workspaceId, lineNumber);
        workSpaceLineRepository.deleteByWorkSpaceIdAndLineNumber(workspaceId, lineNumber);
        normalizeLineNumbers(workspaceId);
    }

    @Transactional
    public List<Integer> cleanupStaleLines(Long workspaceId) {
        List<WorkSpaceLine> lines = workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId);
        List<Integer> removed = new ArrayList<>();

        for (WorkSpaceLine line : lines) {
            if (line.getElementType() == null || line.getElementType() == EntryType.EMPTY_SLOT) {
                continue;
            }

            SchemaElement schemaElement = line.getSchemaElement();
            if (schemaElement != null && schemaElementRepository.existsByIdAndWorkspaceId(schemaElement.getId(), workspaceId)) {
                continue;
            }

            removed.add(line.getLineNumber());
            line.setSchemaElement(null);
            line.setElementType(EntryType.EMPTY_SLOT);
            if (line.getContent() == null) {
                line.setContent("");
            }
        }

        return removed;
    }

    public boolean hasLine(Long workspaceId, int lineNumber) {
        return findLine(workspaceId, lineNumber).isPresent();
    }

    public List<LineMappingSnapshot> getSnapshots(Long workspaceId) {
        cleanupStaleLines(workspaceId);
        return getCurrentSnapshots(workspaceId);
    }

    public List<LineMappingSnapshot> getSnapshots() {
        return getSnapshots(SecurityUtil.getCurrentWorkspaceId());
    }

    public List<LineMappingSnapshot> getCurrentSnapshots(Long workspaceId) {
        return workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId).stream()
                .map(line -> new LineMappingSnapshot(
                        line.getLineNumber(),
                        line.getSchemaElement() == null ? null : line.getSchemaElement().getId(),
                        line.getElementType() == null ? EntryType.EMPTY_SLOT : line.getElementType()
                ))
                .toList();
    }

    public List<LineMappingSnapshot> getCurrentSnapshots() {
        return getCurrentSnapshots(SecurityUtil.getCurrentWorkspaceId());
    }

    public List<LineStateResponse> getLineStates(Long workspaceId) {
        return workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId).stream()
                .map(LineStateResponse::from)
                .toList();
    }

    public List<Integer> findLineNumbersByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }

        Set<Long> elementIdSet = new HashSet<>(elementIds);
        return workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId).stream()
                .filter(line -> line.getSchemaElement() != null)
                .filter(line -> elementIdSet.contains(line.getSchemaElement().getId()))
                .map(WorkSpaceLine::getLineNumber)
                .sorted()
                .toList();
    }

    @Transactional
    public void clearBindingsForLineNumbers(Long workspaceId, Collection<Integer> lineNumbers) {
        if (lineNumbers == null || lineNumbers.isEmpty()) {
            return;
        }

        Set<Integer> lineNumberSet = new HashSet<>(lineNumbers);
        workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId).stream()
                .filter(line -> lineNumberSet.contains(line.getLineNumber()))
                .forEach(line -> {
                    line.setSchemaElement(null);
                    line.setElementType(EntryType.EMPTY_SLOT);
                });
    }

    @Transactional
    public void deleteLinesAndShift(Long workspaceId, Collection<Integer> lineNumbers) {
        if (lineNumbers == null || lineNumbers.isEmpty()) {
            return;
        }

        List<Integer> targetLineNumbers = lineNumbers.stream()
                .distinct()
                .sorted()
                .toList();
        clearBindingsForLineNumbers(workspaceId, targetLineNumbers);
        workSpaceLineRepository.deleteByWorkSpaceIdAndLineNumberIn(workspaceId, targetLineNumbers);
        normalizeLineNumbers(workspaceId);
    }

    @Transactional
    public List<Integer> removeLinesForMissingElements(Long workspaceId) {
        List<WorkSpaceLine> lines = workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId);
        Set<Integer> removedLineNumbers = new HashSet<>();

        lines.removeIf(line -> {
            if (line.getElementType() == null || line.getElementType() == EntryType.EMPTY_SLOT) {
                return false;
            }
            SchemaElement schemaElement = line.getSchemaElement();
            boolean missing = schemaElement == null
                    || !schemaElementRepository.existsByIdAndWorkspaceId(schemaElement.getId(), workspaceId);
            if (missing) {
                removedLineNumbers.add(line.getLineNumber());
            }
            return missing;
        });

        if (!removedLineNumbers.isEmpty()) {
            List<Integer> targetLineNumbers = removedLineNumbers.stream()
                    .sorted()
                    .toList();
            clearBindingsForLineNumbers(workspaceId, targetLineNumbers);
            workSpaceLineRepository.deleteByWorkSpaceIdAndLineNumberIn(workspaceId, targetLineNumbers);
            normalizeLineNumbers(workspaceId);
        }

        return removedLineNumbers.stream().sorted().toList();
    }

    @Transactional
    public void normalizeLineNumbers(Long workspaceId) {
        List<WorkSpaceLine> orderedLines = workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId);
        for (int index = 0; index < orderedLines.size(); index++) {
            orderedLines.get(index).setLineNumber(index);
        }
    }

    /**
     * line number를 1씩 뒤로 미뤄주는 로직을 수행한다.
     * <p> unique 제약 조건에 의해 오류가 발생하는 것을 방지하기 위해
     * <p> line number를 Temporary offset만큼 증가시킨 후 1을 더해주고 최종적으로 다시 Temporary offset만큼 빼준다.
     * @param workspaceId
     * @param startLineNumber
     * @param delta
     */
    private void shiftLineNumbers(Long workspaceId, int startLineNumber, int delta) {
        List<WorkSpaceLine> affectedLines = workSpaceLineRepository.findAllByWorkSpaceIdOrderByLineNumberAsc(workspaceId).stream()
                .filter(line -> line.getLineNumber() >= startLineNumber)
                .toList();
        if (affectedLines.isEmpty()) {
            return;
        }

        workSpaceLineRepository.shiftLineNumbersToTemporaryRange(workspaceId, startLineNumber, TEMPORARY_LINE_OFFSET);
        workSpaceLineRepository.shiftTemporaryLineNumbersToFinalRange(
                workspaceId,
                startLineNumber + TEMPORARY_LINE_OFFSET,
                TEMPORARY_LINE_OFFSET,
                delta
        );
    }
}
