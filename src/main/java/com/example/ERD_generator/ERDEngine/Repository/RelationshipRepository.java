package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RelationshipRepository extends JpaRepository<RelationshipType, Long> {

    // 특정 유저의 특정 관계 조회
    Optional<RelationshipType> findByIdAndUserId(Long relId, Long userId);

    // 특정 유저의 모든 관계 조회
    List<RelationshipType> findAllByUserId(Long userId);

    // 특정 엔티티가 참여하고 있는 모든 관계의 ID를 조회 (연쇄 삭제용)
    @Query("SELECT r.id FROM RelationshipType r JOIN r.participants p WHERE p.entity.id = :entityId")
    List<Long> findIdsByEntityId(@Param("entityId") Long entityId);
}
