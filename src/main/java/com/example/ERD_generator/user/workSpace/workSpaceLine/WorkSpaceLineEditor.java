package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineContent;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKeyPolicy;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link WorkSpace}에 속한 {@link WorkSpaceLine}의 command-side 편집을 담당한다.
 * <p>
 * 라인 생성, 삭제, 내용 변경, 정렬 키 재배치, 스키마 요소 연결을 처리하며
 * 컨트롤러나 상위 애플리케이션 서비스가 라인 정렬 규칙을 직접 알지 않도록 한다.
 */
@Component
@RequiredArgsConstructor
public class WorkSpaceLineEditor {

    private final SortKeyPolicy sortKeyPolicy;
    private final WorkSpaceLineRepository lineRepository;

    /**
     * 새 워크스페이스가 편집 가능한 상태가 되도록 최초 빈 라인을 생성한다.
     *
     * @param workSpaceId 초기화할 워크스페이스 id
     * @return 생성된 최초 빈 라인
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
     * 대상 라인 바로 뒤에 빈 슬롯 라인을 삽입한다.
     * <p>
     * 인접 정렬 키 사이에 공간이 없으면 전체 라인의 sort key를 재배치한 뒤 다시 삽입한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param targetLineId 기준 라인 id
     * @return 새로 삽입된 빈 라인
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

    /**
     * 대상 라인 바로 뒤에 빈 슬롯 라인을 삽입한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param targetLine 기준 라인 엔티티
     * @return 새로 삽입된 빈 라인
     */
    @Transactional
    public WorkSpaceLine insertEmptySlotAfter(Long workSpaceId, WorkSpaceLine targetLine) {
        if (targetLine == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        return insertEmptySlotAfter(workSpaceId, targetLine.getLineId());
    }

    /**
     * 라인 내용을 변경한다.
     * <p>
     * 기존 내용과 새 내용이 같으면 저장소 변경을 생략한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineId 변경할 라인 id
     * @param newContent 새 라인 내용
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

    /**
     * 이미 조회된 라인 엔티티에 새 문자열과 들여쓰기 값을 저장한다.
     *
     * @param line 변경할 라인 엔티티
     * @param content 새 라인 문자열
     * @param indent 새 들여쓰기 깊이
     */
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
     * 라인에 스키마 요소를 연결하거나 빈 슬롯으로 전환한다.
     *
     * @param line 연결 상태를 변경할 라인
     * @param schemaElement 연결할 스키마 요소
     */
    @Transactional
    public void attachSchemaElement(WorkSpaceLine line, SchemaElement schemaElement) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        line.bind(schemaElement);
    }

    @Transactional
    public void detachSchemaElement(WorkSpaceLine line) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        line.unbind();
    }

    /**
     * 특정 라인을 삭제하고 워크스페이스에 최소 한 줄이 남도록 보정한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineId 삭제할 라인 id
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

    /**
     * 이미 조회된 라인 엔티티를 삭제한다.
     *
     * @param line 삭제할 라인 엔티티
     */
    @Transactional
    public void deleteLine(WorkSpaceLine line) {
        if (line == null) {
            throw new IllegalArgumentException("Line does not exist");
        }

        deleteLine(line.getWorkSpaceId(), line.getLineId());
    }

    /**
     * 여러 라인을 한 번에 삭제한다.
     * <p>
     * 요청 라인들이 모두 대상 워크스페이스에 속하는지 확인하고, 모든 라인이 삭제되는 경우는 거부한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineIds 삭제할 라인 id 목록
     */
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

    /**
     * 워크스페이스의 전체 라인 sort key를 균등 간격으로 다시 배치한다.
     *
     * @param workSpaceId 워크스페이스 id
     */
    @Transactional
    public void rebalanceLines(Long workSpaceId) {

        List<WorkSpaceLine> orderedLines = lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workSpaceId);

        List<SortKey> sortKeys = sortKeyPolicy.generateRebalancedKeys(orderedLines.size());

        for (int i = 0; i < orderedLines.size(); i++) {
            orderedLines.get(i).changeSortKey(sortKeys.get(i));
        }
    }

    /**
     * 워크스페이스와 라인 id로 라인을 조회한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineId 라인 id
     * @return 조회된 라인
     */
    private WorkSpaceLine findLineByLineId(Long workSpaceId, String lineId) {
        return lineRepository.findByWorkSpaceIdAndLineId(workSpaceId, lineId)
                .orElseThrow(() -> new IllegalArgumentException("Line not found. Line id: " + lineId));
    }

    /**
     * 정렬 키 재배치 없이 대상 라인 뒤에 빈 라인을 삽입한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param targetLineId 기준 라인 id
     * @return 새로 삽입된 빈 라인
     */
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
     * 워크스페이스에 라인이 하나도 남지 않으면 새 빈 라인을 자동 생성한다.
     *
     * @param workSpaceId 워크스페이스 id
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
