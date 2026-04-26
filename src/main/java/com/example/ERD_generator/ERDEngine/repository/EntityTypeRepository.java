package com.example.ERD_generator.ERDEngine.repository;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EntityTypeRepository extends JpaRepository<EntityType, Long> {

    /**
     * entity의 id와 userId를 전달하고 fetch join을 사용하여 entityType을 얻는다.
     * @param id 엔티티 ID
     * @param userId 유저 ID
     * @return 조회된 {@link EntityType} 객체; 조회되지 않을 시 {@link Optional} 반환
     */
    @Query("select e from EntityType e " +
            "left join fetch e.attributes " +
            "where e.id = :entity_id "+
            "and e.workspaceId = :workspaceId")
    Optional<EntityType> findByIdAndWorkspaceIdwithAttrs(@Param("entity_id") Long id, @Param("workspaceId") Long workspaceId);

    // userId에 속하는 모든 EntityType을 반환
    List<EntityType> findAllByWorkspaceId(Long workspaceId);

    Optional<EntityType> findByNameAndWorkspaceId(String name, Long workspaceId);

}
