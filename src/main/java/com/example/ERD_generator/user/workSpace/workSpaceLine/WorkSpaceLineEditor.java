package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineContent;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKeyPolicy;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link WorkSpace}가 속한 {@link WorkSpaceLine}의 편집 흐름 및 정렬 비즈니스 로직 수행하는 서비스 계층
 *
 */
@Component
public class WorkSpaceLineEditor {

    private final SortKeyPolicy sortKeyPolicy;
    private final WorkSpaceLineRepository lineRepository;

    public WorkSpaceLineEditor(
            SortKeyPolicy sortKeyPolicy,
            WorkSpaceLineRepository lineRepository
    ) {
        this.sortKeyPolicy = sortKeyPolicy;
        this.lineRepository = lineRepository;
    }

    /**
     * {@link WorkSpace}객체가 생성되면 반드시 호출하여 빈 라인이 존재하도록 설정한다.
     * @param workSpaceId
     * @return
     */
    @Transactional
    public WorkSpaceLine initializeLines(Long workSpaceId) {
        if (lineRepository.countByWorkSpaceId(workSpaceId) > 0) {
            throw new IllegalStateException("workspace already has lines");
        }

        WorkSpaceLine initialLine = WorkSpaceLine.blank(workSpaceId, sortKeyPolicy.initialKey());
        return lineRepository.save(initialLine);
    }

    /**
     * 특정 라인 뒤에 빈 라인을 삽입한다.
     * @param workSpaceId
     * @param targetLineId
     * @return
     */
    @Transactional
    public WorkSpaceLine insertEmptySlotAfter(Long workSpaceId, String targetLineId) {
        try {
            return insertWithoutRebalancing(workSpaceId, targetLineId);
        } catch (RebalncingRequiredException e) {
            rebalanceLines(workSpaceId);
            return insertWithoutRebalancing(workSpaceId, targetLineId);
        }
    }

    @Transactional
    public WorkSpaceLine insertEmptySlotAfter(Long workSpaceId, WorkSpaceLine targetLine) {
        if (targetLine == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        return insertEmptySlotAfter(workSpaceId, targetLine.getLineId());
    }

    /**
     * 라인의 내용을 수정한다. 변경하고자 하는 내용과 기존의 내용이 동일할 경우에만 변경한다.
     * @param workSpaceId
     * @param lineId
     * @param newContent
     */
    @Transactional
    public void updateLineContent(
            Long workSpaceId,
            String lineId,
            LineContent newContent
    ) {
        WorkSpaceLine line = findLineByLineId(workSpaceId, lineId);

        if (line.hasSameContent(newContent)) {
            return;
        }

        line.updateContent(newContent);

    }

    @Transactional
    public void saveLineContent(WorkSpaceLine line, String content, int indent) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        LineContent newContent = LineContent.of(content, indent);
        if (line.hasSameContent(newContent)) {
            return;
        }

        line.updateContent(newContent);
    }

    /**
     * 라인에 {@link SchemaElement}를 바인딩한다.
     * @param line
     * @param schemaElement
     * @param entryType
     */
    @Transactional
    public void attachSchemaElement(WorkSpaceLine line, SchemaElement schemaElement, EntryType entryType) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }
        if (entryType == EntryType.EMPTY_SLOT) {
            line.unbind();
            return;
        }

        line.bind(schemaElement);
    }

    /**
     * 특정 라인을 삭제한다.
     * @param workSpaceId
     * @param lineId
     */
    @Transactional
    public void deleteLine(
            Long workSpaceId,
            String lineId
    ) {
        WorkSpaceLine line = findLineByLineId(workSpaceId, lineId);
        lineRepository.delete(line);
        lineRepository.flush();

        ensureAtLeastOneBlankLine(workSpaceId);
    }

    @Transactional
    public void deleteLine(WorkSpaceLine line) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        deleteLine(line.getWorkSpaceId(), line.getLineId());
    }

    @Transactional
    public void deleteLines(
            Long workSpaceId,
            List<String> lineIds
    ) {
        if (lineIds == null || lineIds.isEmpty()) {
            return;
        }

        List<String> distinctLineIds = lineIds.stream()
                .filter(lineId -> lineId != null && !lineId.isBlank())
                .distinct()
                .toList();

        if (distinctLineIds.isEmpty()) {
            return;
        }

        long deleteTargetCount =
                lineRepository.countByWorkSpaceIdAndLineIdIn(workSpaceId, distinctLineIds);
        if (deleteTargetCount != distinctLineIds.size()) {
            throw new IllegalArgumentException("Some lines do not belong to workspace or do not exist.");
        }

        long currentLineCount = lineRepository.countByWorkSpaceId(workSpaceId);
        if (currentLineCount <= deleteTargetCount) {
            throw new IllegalArgumentException("Workspace must have at least one line.");
        }

        lineRepository.deleteByWorkSpaceIdAndLineIdIn(workSpaceId, distinctLineIds);
        lineRepository.flush();
        ensureAtLeastOneBlankLine(workSpaceId);
    }

    @Transactional
    public void rebalanceLines(Long workSpaceId) {

        List<WorkSpaceLine> orderedLines = lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workSpaceId);

        List<SortKey> sortKeys = sortKeyPolicy.generateRebalancedKeys(orderedLines.size());

        for (int i = 0; i < orderedLines.size(); i++) {
            orderedLines.get(i).changeSortKey(sortKeys.get(i));
        }
    }

    private WorkSpaceLine findLineByLineId(Long workSpaceId, String lineId) {
        return lineRepository.findByWorkSpaceIdAndLineId(workSpaceId, lineId)
                .orElseThrow(() -> new IllegalArgumentException("Line not found. Line id: " + lineId));
    }

    private WorkSpaceLine insertWithoutRebalancing(
            Long workSpaceId,
            String targetLineId
    ) {
        WorkSpaceLine targetLine = findLineByLineId(workSpaceId, targetLineId);


        WorkSpaceLine nextLine = lineRepository.findNextLine(workSpaceId, targetLine.getSortKey().getValue())
                .orElse(null);

        SortKey newSortKey = sortKeyPolicy.generateBetween(
                targetLine.getSortKey(),
                nextLine == null ? null : nextLine.getSortKey()
        );

        WorkSpaceLine newLine = WorkSpaceLine.blank(workSpaceId, newSortKey);

        return lineRepository.save(newLine);
    }

    /**
     * 워크스페이스는 기본적으로 최소한 하나의 라인을 가져야 하기 때문에
     * 모든 라인이 삭제되었을 경우 새로운 빈 라인을 자동 생성해야 한다.
     * @param workSpaceId
     */
    private void ensureAtLeastOneBlankLine(Long workSpaceId) {
        if (lineRepository.countByWorkSpaceId(workSpaceId) > 0) {
            return;
        }

        WorkSpaceLine blankLine = WorkSpaceLine.blank(
                workSpaceId,
                sortKeyPolicy.initialKey()
        );

        lineRepository.save(blankLine);
    }


}
