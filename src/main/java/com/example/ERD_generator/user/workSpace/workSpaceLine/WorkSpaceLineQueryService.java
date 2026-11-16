package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 라인 자체를 조회하는 query service이다.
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
     * Upsert 요청의 line id 또는 화면 표시 라인 번호로 대상 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param request 라인 생성/수정 요청
     * @return 생성/수정 대상 라인
     */
    @Transactional(readOnly = true)
    public WorkSpaceLine findLineByUpsertRequest(Long workspaceId, UpsertLineRequest request) {
        if (request.lineNumber() == null || request.lineNumber() < 1) {
            throw new IllegalArgumentException("line number is invalid");
        }

        if (request.lineId() != null && !request.lineId().isBlank()) {
            return findLineById(workspaceId, request.lineId());
        }

        return findLineByDisplayNumber(workspaceId, request.lineNumber());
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
