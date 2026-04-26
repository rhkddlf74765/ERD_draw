package com.example.ERD_generator.ERDEngine.repository;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RelationshipRepository extends JpaRepository<RelationshipType, Long> {

    /**
     * 특정 유저의 특정 관계 조회
     * <p>
     *     순수하게 {@link RelationshipType} 만 조회한다.
     *     연관된 {@code participants} 리스트는 Lazy loading으로 인해 실제 접근 시점 전까지 DB에서 가져오지 않는다.
     * </p>
     * @param relId 관계 ID
     * @param userId 유저 ID
     * @return 조회된 관계 정보를 포함하는 {@link RelationshipType}; 존재하지 않을 경우 빈 {@code Optional} 반환
     */
    Optional<RelationshipType> findByIdAndWorkspaceId(Long relId, Long workspaceId);

    /**
     * 특정 유저의 모든 관계 조회
     * <p>
     *     한 유저가 생성하고 관리하는 모든 저장된 {@link RelationshipType}객체들을 조회한다.
     * </p>
     * @param userId 유저 ID
     * @return {@link RelationshipType} 들로 이루어진 {@link List}
     */
    List<RelationshipType> findAllByWorkspaceId(Long workspaceId);


    /**
     * 특정 EntityType을 가리키는 RelationshipParticipant를 삭제한다.
     * <p>
     *     Cascading 원칙에 의해 EntityType을 삭제하기 전에 그것을 참조하고 있던 Participant들 부터 제거해야 한다.
     * </p>
     * @param entityId 엔티티 ID
     */
    @Modifying
    @Query("DELETE FROM RelationshipParticipant p WHERE p.entity.id = :entityId")
    void deleteParticipantByEntityId(@Param("entityId") long entityId);

    /**
     * 특정 엔티티가 참여자로 있는 모든 관계 조회 (연쇄 삭제용)
     * 한 엔티티는 여러 관계에 참여자로 존재할 수 있으므로 리스트로 반환한다.
     * @param entityId 엔티티 ID
     * @return 저장된 {@link RelationshipType}를 {@link List}형태로 반환
     */
    @Query("SELECT r FROM RelationshipType r JOIN r.participants p WHERE p.entity.id = :entityId")
    List<RelationshipType> findAllByEntityId(@Param("entityId") Long entityId);

    @Query("SELECT r FROM RelationshipType r WHERE r.workspaceId = :workspaceId AND r.name = :relName")
    RelationshipType findbyNameAndWorkspaceId(@Param("relName") String relName, @Param("workspaceId") Long workspaceId);
}
