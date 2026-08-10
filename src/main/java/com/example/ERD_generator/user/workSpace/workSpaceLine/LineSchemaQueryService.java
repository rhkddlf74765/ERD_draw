package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 라인과 SchemaElement의 연결 상태를 기준으로 라인을 조회하는 query service이다.
 */
@Service
@RequiredArgsConstructor
public class LineSchemaQueryService {

    private final WorkSpaceLineFinder lineFinder;

    /**
     * 스키마 요소 id 목록과 연결된 라인들을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param elementIds 스키마 요소 id 목록
     * @return 대상 요소에 연결된 라인 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceLine> findLinesByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }

        return lineFinder.findByElementIds(workspaceId, elementIds);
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
}
