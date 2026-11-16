package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 라인 repository 조회를 한 곳에 모아 제공하는 finder이다.
 */
@Component
@RequiredArgsConstructor
public class WorkSpaceLineFinder {

    private final WorkSpaceLineRepository lineRepository;

    /**
     * 워크스페이스와 line id로 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineId 라인 id
     * @return 조회된 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findById(Long workspaceId, String lineId) {
        return lineRepository.findByWorkSpaceIdAndLineId(workspaceId, lineId)
                .orElseThrow(() -> new IllegalArgumentException("line not found"));
    }

    /**
     * 워크스페이스의 모든 라인을 sort key 순서로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @return 정렬된 라인 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceLine> findAllOrdered(Long workspaceId) {
        return lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId);
    }

    /**
     * 화면 표시 순서로 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineNumber 화면 표시 라인 번호
     * @return 조회된 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findByDisplayNumber(Long workspaceId, int lineNumber) {
        if (lineNumber < 1) {
            throw new IllegalArgumentException("line number is invalid");
        }

        List<WorkSpaceLine> lines = findAllOrdered(workspaceId);
        int lineIndex = lineNumber - 1;
        if (lineIndex >= lines.size()) {
            throw new IllegalArgumentException("line number is invalid");
        }

        return lines.get(lineIndex);
    }

    /**
     * 스키마 요소 id 목록과 연결된 라인들을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param elementIds 스키마 요소 id 목록
     * @return 대상 요소에 연결된 라인 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceLine> findByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }

        return lineRepository.findAllByWorkSpaceIdAndElementIds(workspaceId, new ArrayList<>(elementIds));
    }

    /**
     * line id를 화면 표시 라인 번호로 변환한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineId 라인 id
     * @return 화면 표시 라인 번호
     */
    @Transactional(readOnly = true)
    public int resolveDisplayLineNumber(Long workspaceId, String lineId) {
        List<WorkSpaceLine> lines = findAllOrdered(workspaceId);
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).getLineId().equals(lineId)) {
                return index + 1;
            }
        }

        throw new IllegalArgumentException("line not found");
    }

    /**
     * 현재 라인 앞에서 부모 후보가 될 수 있는 가장 가까운 스키마 라인을 조회한다.
     *
     * @param line 기준 라인
     * @return 부모 후보 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findParentCandidateBefore(WorkSpaceLine line) {
        if (line == null) {
            throw new IllegalArgumentException("line is null");
        }

        return lineRepository.findParentCandidatesBefore(
                line.getWorkSpaceId(),
                line.getSortKey().getValue(),
                PageRequest.of(0, 1)
        ).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("parent line not found"));
    }
}
