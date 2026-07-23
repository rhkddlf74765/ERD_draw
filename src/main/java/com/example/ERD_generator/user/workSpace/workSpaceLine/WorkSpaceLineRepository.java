package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.WorkSpaceLineSliceRow;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 워크스페이스 라인 저장과 조회를 담당하는 JPA 리포지토리이다.
 */
public interface WorkSpaceLineRepository extends JpaRepository<WorkSpaceLine, Long>, WorkSpaceLineCustomRepository {

    long countByWorkSpaceId(Long workSpaceId);

    Optional<WorkSpaceLine> findByWorkSpaceIdAndLineId(Long workSpaceId, String lineId);

    /**
     * 워크스페이스의 모든 라인을 sort key 오름차순으로 조회한다.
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
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from WorkSpaceLine line
            where line.workSpaceId = :workSpaceId
              and line.lineId in :lineIds
            """)
    void deleteByWorkSpaceIdAndLineIdIn(@Param("workSpaceId") Long workSpaceId,
                                        @Param("lineIds") List<String> lineIds);

    long countByWorkSpaceIdAndLineIdIn(Long workSpaceId, List<String> lineIds);

    /**
     * 특정 스키마 요소 id에 연결된 라인들을 sort key 순서로 조회한다.
     */
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpaceId = :workspaceId
              and line.lineBinding.schemaElementId in :elementIds
            order by line.sortKey.value asc
            """)
    List<WorkSpaceLine> findAllByWorkSpaceIdAndElementIds(
            @Param("workspaceId") Long workspaceId,
            @Param("elementIds") List<Long> elementIds
    );

    /**
     * 프론트엔드의 가상 스크롤을 위해 필요한 라인 필드만 DTO로 조회한다.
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
