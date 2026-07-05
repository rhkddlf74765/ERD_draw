package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * command 처리 중 필요한 워크스페이스 라인 엔티티를 조회하는 서비스이다.
 */
@Service
@RequiredArgsConstructor
public class WorkSpaceLineQueryService {

    private final WorkSpaceLineFinder lineFinder;

    /**
     * 워크스페이스와 line id로 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineId 라인 id
     * @return 조회된 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findLineById(Long workspaceId, String lineId) {
        return lineFinder.findById(workspaceId, lineId);
    }

    /**
     * 화면 표시 순서로 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineNumber 화면 표시 라인 번호
     * @return 조회된 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findLineByDisplayNumber(Long workspaceId, int lineNumber) {
        return lineFinder.findByDisplayNumber(workspaceId, lineNumber);
    }

    /**
     * 스키마 요소 id 목록과 연결된 라인들을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param elementIds 스키마 요소 id 목록
     * @return 대상 요소에 연결된 라인 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceLine> findLinesByElementIds(Long workspaceId, Collection<Long> elementIds) {
        return lineFinder.findByElementIds(workspaceId, elementIds);
    }

    /**
     * 워크스페이스의 전체 라인 상태를 화면 표시 순서로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @return 전체 라인 상태 목록
     */
    @Transactional(readOnly = true)
    public List<LineStateResponse> getLineStates(Long workspaceId) {
        List<WorkSpaceLine> lines = lineFinder.findAllOrdered(workspaceId);
        return toLineStates(lines);
    }

    /**
     * 워크스페이스의 전체 라인 매핑을 화면 표시 순서로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @return 전체 라인 매핑 대상 라인 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceLine> getLineMappings(Long workspaceId) {
        return lineFinder.findAllOrdered(workspaceId);
    }

    /**
     * 지정된 line id 목록의 라인 상태를 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineIds 조회할 line id 목록
     * @return 지정된 라인 상태 목록
     */
    @Transactional(readOnly = true)
    public List<LineStateResponse> getLineStatesByLineIds(Long workspaceId, Collection<String> lineIds) {
        if (lineIds == null || lineIds.isEmpty()) {
            return List.of();
        }

        List<WorkSpaceLine> lines = lineFinder.findAllOrdered(workspaceId);
        return toLineStates(lines).stream()
                .filter(line -> lineIds.contains(line.lineId()))
                .toList();
    }

    /**
     * 지정된 line id 목록의 라인 매핑을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param lineIds 조회할 line id 목록
     * @return 지정된 라인 매핑 목록
     */
    @Transactional(readOnly = true)
    public List<LineMappingSnapshot> getLineMappingsByLineIds(Long workspaceId, Collection<String> lineIds) {
        if (lineIds == null || lineIds.isEmpty()) {
            return List.of();
        }

        return lineFinder.findAllOrdered(workspaceId).stream()
                .filter(line -> lineIds.contains(line.getLineId()))
                .map(LineMappingSnapshot::from)
                .toList();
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
        return lineFinder.resolveDisplayLineNumber(workspaceId, lineId);
    }

    /**
     * 현재 라인 앞에서 부모 후보가 될 수 있는 가장 가까운 스키마 라인을 조회한다.
     *
     * @param line 기준 라인
     * @return 부모 후보 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findParentCandidateBefore(WorkSpaceLine line) {
        return lineFinder.findParentCandidateBefore(line);
    }

    private List<LineStateResponse> toLineStates(List<WorkSpaceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        return java.util.stream.IntStream.range(0, lines.size())
                .mapToObj(index -> toLineState(lines.get(index), index))
                .toList();
    }

    private LineStateResponse toLineState(WorkSpaceLine line, int index) {
        return new LineStateResponse(
                line.getLineId(),
                index,
                line.getSortKey().getValue(),
                line.getContent(),
                line.getIndent()
        );
    }
}
