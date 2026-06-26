package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkSpaceLineQueryService {

    private final WorkSpaceLineRepository lineRepository;

    @Transactional(readOnly = true)
    public WorkSpaceLine findLineById(Long workspaceId, String lineId) {
        return lineRepository.findByWorkSpaceIdAndLineId(workspaceId, lineId)
                .orElseThrow(() -> new IllegalArgumentException("line not found"));
    }

    @Transactional(readOnly = true)
    public WorkSpaceLine findLineByDisplayNumber(Long workspaceId, int lineNumber) {
        List<WorkSpaceLine> lines = lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId);
        if (lineNumber >= lines.size()) {
            throw new IllegalArgumentException("line number is invalid");
        }

        return lines.get(lineNumber);
    }

    @Transactional(readOnly = true)
    public List<WorkSpaceLine> findLinesByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }

        return lineRepository.findAllByWorkSpaceIdAndElementIds(workspaceId, new ArrayList<>(elementIds));
    }

    @Transactional(readOnly = true)
    public int resolveDisplayLineNumber(Long workspaceId, String lineId) {
        List<WorkSpaceLine> lines = lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId);
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).getLineId().equals(lineId)) {
                return index;
            }
        }

        throw new IllegalArgumentException("line not found");
    }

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
