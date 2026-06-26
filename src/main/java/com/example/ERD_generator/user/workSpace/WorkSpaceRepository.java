package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkSpaceRepository extends JpaRepository<WorkSpace, Long> {

    /**
     * WorkSpace의 기본 정보를 반환한다.
     * @param ownerId
     * @return
     */
    @Query("""
            select new com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse(
                workspace.id,
                workspace.name,
                workspace.selected,
                workspace.sqlDialect,
                workspace.createdAt,
                workspace.updatedAt
            )
            from WorkSpace workspace
            where workspace.owner.id = :ownerId
            order by workspace.updatedAt desc
            """)
    List<WorkSpaceSummaryResponse> findWorkspaceSummariesByOwnerIdOrderByUpdatedAtDesc(@Param("ownerId") Long ownerId);

    List<WorkSpace> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    Optional<WorkSpace> findByIdAndOwnerId(Long id, Long ownerId);

    Optional<WorkSpace> findSelectionViewByIdAndOwnerId(Long id, Long ownerId);

    Optional<WorkSpace> findByOwnerIdAndSelectedTrue(Long ownerId);
}
