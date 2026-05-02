package com.example.ERD_generator.user;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkSpaceLineRepository extends JpaRepository<WorkSpaceLine, Long> {
    List<WorkSpaceLine> findAllByWorkSpaceIdOrderByLineNumberAsc(Long workspaceId);
    void deleteAllByWorkSpaceId(Long workspaceId);
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from WorkSpaceLine line
            where line.workSpace.id = :workspaceId
              and line.lineNumber = :lineNumber
            """)
    void deleteByWorkSpaceIdAndLineNumber(
            @Param("workspaceId") Long workspaceId,
            @Param("lineNumber") int lineNumber
    );
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from WorkSpaceLine line
            where line.workSpace.id = :workspaceId
              and line.lineNumber in :lineNumbers
            """)
    void deleteByWorkSpaceIdAndLineNumberIn(
            @Param("workspaceId") Long workspaceId,
            @Param("lineNumbers") List<Integer> lineNumbers
    );
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update WorkSpaceLine line
            set line.lineNumber = line.lineNumber + :temporaryOffset
            where line.workSpace.id = :workspaceId
              and line.lineNumber >= :startLineNumber
            """)
    void shiftLineNumbersToTemporaryRange(
            @Param("workspaceId") Long workspaceId,
            @Param("startLineNumber") int startLineNumber,
            @Param("temporaryOffset") int temporaryOffset
    );
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update WorkSpaceLine line
            set line.lineNumber = line.lineNumber - :temporaryOffset + :delta
            where line.workSpace.id = :workspaceId
              and line.lineNumber >= :temporaryStartLineNumber
            """)
    void shiftTemporaryLineNumbersToFinalRange(
            @Param("workspaceId") Long workspaceId,
            @Param("temporaryStartLineNumber") int temporaryStartLineNumber,
            @Param("temporaryOffset") int temporaryOffset,
            @Param("delta") int delta
    );
    Optional<WorkSpaceLine> findByWorkSpaceIdAndLineNumber(Long workspaceId, int lineNumber);
    List<WorkSpaceLine> findAllByWorkSpaceIdAndElementTypeOrderByLineNumberAsc(Long workspaceId, EntryType elementType);
    @Query("""
            select line
            from WorkSpaceLine line
            where line.workSpace.id = :workspaceId
              and line.lineNumber < :lineNumber
              and line.elementType in :elementTypes
            order by line.lineNumber desc
            """)
    List<WorkSpaceLine> findParentCandidates(
            @Param("workspaceId") Long workspaceId,
            @Param("lineNumber") int lineNumber,
            @Param("elementTypes") List<EntryType> elementTypes
    );
}
