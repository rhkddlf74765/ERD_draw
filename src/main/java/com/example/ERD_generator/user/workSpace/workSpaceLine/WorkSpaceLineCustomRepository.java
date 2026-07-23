package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkSpaceLineCustomRepository {

    /**
     * 리밸런싱된 sortKey 목록을 JDBC Batch Update로 한 번에 반영한다.
     */
    void batchUpdateSortKeys(List<WorkSpaceLine> lines);

    /**
     * 지정한 sort key보다 뒤에 있는 첫 라인을 조회한다.
     */
    Optional<WorkSpaceLine> findNextLine(Long workspaceId, Long sortKey);

    /**
     * 워크스페이스의 마지막 라인을 조회한다.
     */
    Optional<WorkSpaceLine> findFirstByWorkSpaceIdOrderBySortKeyDesc(Long workspaceId);

    /**
     * 현재 라인보다 앞에 있는 부모 후보 스키마 라인을 조회한다. (기본 EntryType 적용)
     */
    default List<WorkSpaceLine> findParentCandidatesBefore(
            Long workspaceId,
            Long sortKey,
            Pageable pageable
    ) {
        return findParentCandidatesBefore(
                workspaceId,
                sortKey,
                List.of(EntryType.ENTITY, EntryType.RELATIONSHIP),
                pageable
        );
    }

    /**
     * ownerTypes를 직접 지정하여 현재 라인보다 앞에 있는 스키마 요소 연결 라인을 조회한다.
     */
    List<WorkSpaceLine> findParentCandidatesBefore(
            Long workspaceId,
            Long sortKey,
            Collection<EntryType> ownerTypes,
            Pageable pageable
    );

}
