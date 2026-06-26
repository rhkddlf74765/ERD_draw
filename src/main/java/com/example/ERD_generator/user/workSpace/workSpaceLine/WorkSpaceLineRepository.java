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

public interface WorkSpaceLineRepository extends JpaRepository<WorkSpaceLine, Long> {

    long countByWorkSpaceId(Long workSpaceId);

    /**
     * workspace id와 line id로 {@link WorkSpaceLine}객체를 조회한다.
     * @param workSpaceId
     * @param lineId
     * @return
     */
    @Deprecated
    Optional<WorkSpaceLine> findByWorkSpaceIdAndLineId(Long workSpaceId, String lineId);

    /**
     * 전달된 SortKey 다음 값을 갖는 {@link WorkSpaceLine}객체를 조회한다.
     * @param workspaceId
     * @param sortKey
     * @return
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
     * Workspace가 가지는 모든 라인들 중 전달된 sort key보다 큰 라인들을
     * 오름차순으로 정렬한 리스트를 반환한다.
     * @param workspaceId
     * @param sortKey
     * @param pageable
     * @return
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
     * 맨 처음 line을 조회한다.
     * @param workspaceId
     * @return
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
            order by line.sortKey.value desc
            """)
    @Deprecated
    Optional<WorkSpaceLine> findFirstByWorkSpaceIdOrderBySortKeyDesc(@Param("workspaceId") Long workspaceId);

    /**
     * 특정 workspace가 가지는 모든 라인을 sort key 오름차순으로 정렬된 리스트로 반환한다.
     * @param workspaceId
     * @return
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
            order by line.sortKey.value asc
            """)
    List<WorkSpaceLine> findAllByWorkSpaceIdOrderBySortKeyAsc(@Param("workspaceId") Long workspaceId);

    /**
     * 전달된 Workspace에서 line id에 대응되는 모든 라인들을 삭제한다.
     * @param lineIds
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
     * 전달된 lineId 리스트에 속한 라인 객체들이 워크스페이스에 몇 개 있는지 확인한다.
     * @param workSpaceId
     * @param lineIds
     * @return
     */
    long countByWorkSpaceIdAndLineIdIn(Long workSpaceId, List<String> lineIds);

    /**
     * 특정 타입의 모든 라인들을 조회한다.
     * @param workspaceId
     * @param elementIds
     * @return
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
     * 현재 라인보다 앞에 있는 라인들 중, 스키마 요소에 바인딩된 라인을 조회한다.
     * <p>
     * {@link com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute}같은 하위 요소를 추가할 때
     * 부모가 될 수 있는 직전 스키마 라인을 찾는데 사용한다.
     * <br>
     * 종속관계 대상이 될 수 있는 라인을 반환한다.
     * @param workspaceId
     * @param sortKey
     * @param pageable
     * @return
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
     * 프론트에 가상 스크롤을 지원하기 위한 라인 조회 메서드
     * 화면에 필요한 일부 라인만 DTO로 직접 조회한다.
     * @param workSpaceId
     * @param pageable
     * @return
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
