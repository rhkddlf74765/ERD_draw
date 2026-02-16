package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    // 해당 userId를 가지는 모든 attribute를 조회
    List<Attribute> findAllByUserId(Long userId);

    Optional<Attribute> findByIdAndUserId(Long id, Long userId);

    // Attribute 필드에 parent가 존재하지 않기 때문에 JPA를 이용 불가능
    // 네이티브 쿼리를 이용해서 parent 객체를 가져온다.
    @Query(value = "SELECT s.* FROM schema_element s " +
            "JOIN attribute_element a ON s.id = a.owner_id " +
            "WHERE a.id = :attrId AND s.user_id = :userId",
            nativeQuery = true)
    Optional<SchemaElement> findParentByAttributeId(@Param("attrId") Long attrId, @Param("userId") Long userId);
}
