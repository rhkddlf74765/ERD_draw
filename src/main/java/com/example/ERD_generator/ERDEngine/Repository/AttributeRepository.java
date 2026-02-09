package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    // 외래키(owner_id)를 기준으로 모든 Attribute를 찾는 쿼리
    // EntityType의 ID를 넘겨서 해당 엔티티에 속한 속성들만 조회
    @Query(value = "SELECT * FROM attribute_table_name WHERE owner_id = :entityId", nativeQuery = true)
    List<Attribute> findAllByOwnerId(@Param("entityId") Long entityId);

}
