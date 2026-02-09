package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface EntityTypeRepository extends JpaRepository<EntityType, Long> {

    // fetch join을 사용하는 새로운 메서드 추가
    @Query("select e from EntityType e " +
            "left join fetch e.attributes " +
            "where e.id = :attr_id")
    Optional<EntityType> findEntityAndAttributesByEntityId(@Param("attr_id") Long id);
}
