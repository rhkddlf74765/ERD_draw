package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * 워크스페이스 엔티티 조회와 저장을 담당하는 JPA 리포지토리이다.
 */
@Repository
public interface WorkSpaceRepository extends JpaRepository<WorkSpace, Long> {

    /**
     * 특정 사용자가 가진 워크스페이스 목록을 요약 DTO로 직접 조회한다.
     *
     * @param ownerId 소유 사용자 id
     * @return 최근 수정 시각 내림차순으로 정렬된 워크스페이스 요약 목록
     */
    @Query("""
            select new com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse(
                workspace.id,
                workspace.name,
                workspace.selected,
                workspace.practice,
                workspace.sqlDialect,
                workspace.createdAt,
                workspace.updatedAt
            )
            from WorkSpace workspace
            where workspace.owner.id = :ownerId
            order by workspace.updatedAt desc
            """)
    List<WorkSpaceSummaryResponse> findWorkspaceSummariesByOwnerIdOrderByUpdatedAtDesc(@Param("ownerId") Long ownerId);

    /**
     * 사용자의 실습 작업 공간을 찾는다. 사용자당 하나뿐이다(V4의 부분 유니크 인덱스).
     *
     * @param ownerId 소유 사용자 id
     * @return 실습 작업 공간. 없으면 빈 값
     */
    Optional<WorkSpace> findByOwnerIdAndPracticeTrue(Long ownerId);

    /**
     * 특정 사용자의 워크스페이스 엔티티를 최근 수정 시각 내림차순으로 조회한다.
     *
     * @param ownerId 소유 사용자 id
     * @return 워크스페이스 엔티티 목록
     */
    List<WorkSpace> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    /**
     * 워크스페이스 id와 소유자 id가 모두 일치하는 워크스페이스를 조회한다.
     *
     * @param id 워크스페이스 id
     * @param ownerId 소유 사용자 id
     * @return 소유권이 확인된 워크스페이스
     */
    Optional<WorkSpace> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * 선택 화면에서 사용할 워크스페이스를 소유자 조건과 함께 조회한다.
     *
     * @param id 워크스페이스 id
     * @param ownerId 소유 사용자 id
     * @return 선택 대상 워크스페이스
     */
    Optional<WorkSpace> findSelectionViewByIdAndOwnerId(Long id, Long ownerId);

    /**
     * 사용자가 현재 선택한 워크스페이스를 조회한다.
     *
     * @param ownerId 소유 사용자 id
     * @return 선택된 워크스페이스
     */
    Optional<WorkSpace> findByOwnerIdAndSelectedTrue(Long ownerId);
}
