package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EntityTypeRepository extends JpaRepository<EntityType, Long> {

    // entity의 id와 userId를 전달하고 fetch join을 사용하여 entityType을 얻음
    @Query("select e from EntityType e " +
            "left join fetch e.attributes " +
            "where e.id = :entity_id "+
            "and e.userId = :userId")
    Optional<EntityType> findByIdAndUserIdwithAttrs(@Param("entity_id") Long id, @Param("userId") Long userId);

    // userId에 속하는 모든 EntityType을 반환
    List<EntityType> findAllByUserId(Long userId);

}
