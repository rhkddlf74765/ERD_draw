package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.WorkSpaceLineSliceRow;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 워크스페이스 라인 저장과 조회를 담당하는 JPA 리포지토리이다.
 */
public interface WorkSpaceLineRepository extends JpaRepository<WorkSpaceLine, Long> {

    /**
     * 워크스페이스가 가진 라인 수를 조회한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @return 라인 수
     */
    long countByWorkSpaceId(Long workSpaceId);

    /**
     * 워크스페이스 id와 line id로 라인을 조회한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineId 라인 id
     * @return 조회된 라인
     */
    @Deprecated
    Optional<WorkSpaceLine> findByWorkSpaceIdAndLineId(Long workSpaceId, String lineId);

    /**
     * 지정한 sort key보다 뒤에 있는 첫 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param sortKey 기준 sort key
     * @return 다음 라인
     */
    @Deprecated
    default Optional<WorkSpaceLine> findNextLine(Long workspaceId, Long sortKey) {
        return findByWorkSpaceIdAndSortKey_ValueGreaterThanOrderBySortKey_ValueAsc(
                workspaceId,
                sortKey,
                PageRequest.of(0, 1)
        ).stream().findFirst();
    }

    /**
     * 기준 sort key보다 큰 라인들을 오름차순으로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param sortKey 기준 sort key
     * @param pageable 조회 범위
     * @return 기준 라인 뒤의 라인 목록
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
              and line.sortKey.value > :sortKey
            order by line.sortKey.value asc
            """)
    List<WorkSpaceLine> findByWorkSpaceIdAndSortKey_ValueGreaterThanOrderBySortKey_ValueAsc(
            @Param("workspaceId") Long workspaceId,
            @Param("sortKey") Long sortKey,
            Pageable pageable
    );

    /**
     * 워크스페이스의 마지막 라인을 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @return sort key가 가장 큰 라인
     */
    @Deprecated
    default Optional<WorkSpaceLine> findFirstByWorkSpaceIdOrderBySortKeyDesc(Long workspaceId) {
        return findByWorkSpaceIdOrderBySortKeyValueDesc(
                workspaceId,
                PageRequest.of(0, 1)
        ).stream().findFirst();
    }

    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
            order by line.sortKey.value desc
            """)
    List<WorkSpaceLine> findByWorkSpaceIdOrderBySortKeyValueDesc(
            @Param("workspaceId") Long workspaceId,
            Pageable pageable
    );

    /**
     * 워크스페이스의 모든 라인을 sort key 오름차순으로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @return 정렬된 전체 라인 목록
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
            order by line.sortKey.value asc
            """)
    List<WorkSpaceLine> findAllByWorkSpaceIdOrderBySortKeyAsc(@Param("workspaceId") Long workspaceId);

    /**
     * 워크스페이스 안에서 지정된 line id 목록에 해당하는 라인들을 삭제한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineIds 삭제할 라인 id 목록
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from WorkSpaceLine line
            where line.workSpaceId = :workSpaceId
            and line.lineId in :lineIds
            """
    )
    void deleteByWorkSpaceIdAndLineIdIn(@Param("workSpaceId") Long workSpaceId,
                                         @Param("lineIds") List<String> lineIds);

    /**
     * 지정된 line id 목록 중 워크스페이스에 실제로 속한 라인 개수를 센다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param lineIds 확인할 라인 id 목록
     * @return 워크스페이스에 속한 대상 라인 수
     */
    long countByWorkSpaceIdAndLineIdIn(Long workSpaceId, List<String> lineIds);

    /**
     * 특정 스키마 요소 id에 연결된 라인들을 sort key 순서로 조회한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param elementIds 스키마 요소 id 목록
     * @return 대상 스키마 요소에 연결된 라인 목록
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
              and line.lineBinding.schemaElement.id in :elementIds
            order by line.sortKey.value asc
            """)
    List<WorkSpaceLine> findAllByWorkSpaceIdAndElementIds(
            @Param("workspaceId") Long workspaceId,
            @Param("elementIds") List<Long> elementIds
    );


    /**
     * 현재 라인보다 앞에 있는 스키마 요소 연결 라인을 조회한다.
     * <p>
     * 하위 요소를 추가할 때 부모가 될 수 있는 직전 스키마 라인을 찾는 데 사용한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param sortKey 현재 라인의 sort key
     * @param pageable 조회 범위
     * @return 현재 라인 앞의 부모 후보 라인 목록
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
              and line.sortKey.value < :sortKey
              and line.lineBinding.schemaElement is not null
            order by line.sortKey.value desc
            """)
    List<WorkSpaceLine> findParentCandidatesBefore(
            @Param("workspaceId") Long workspaceId,
            @Param("sortKey") Long sortKey,
            Pageable pageable
    );

    /**
     * 프론트엔드의 가상 스크롤을 위해 필요한 라인 필드만 DTO로 조회한다.
     *
     * @param workSpaceId 워크스페이스 id
     * @param pageable 조회 범위
     * @return 라인 슬라이스
     */
    @Query("""
            select new com.example.ERD_generator.user.workSpace.workSpaceLine.dto.WorkSpaceLineSliceRow(
                line.lineId,
                line.sortKey.value,
                line.lineContent.content,
                line.lineContent.indent
            )
            from WorkSpaceLine line
            where line.workSpaceId = :workSpaceId
            order by line.sortKey.value asc
            """)
    Slice<WorkSpaceLineSliceRow> findSliceRowsByWorkSpaceId(
            @Param("workSpaceId") Long workSpaceId,
            Pageable pageable
    );
}
