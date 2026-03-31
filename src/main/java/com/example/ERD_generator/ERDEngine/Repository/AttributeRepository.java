package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    // 해당 userId를 가지는 모든 attribute를 조회

    /**
     * 해당 userId를 가지는 모든 Attribute를 조회한다.
     * @param userId
     * @return {@link Attribute}로 구성된 {@link List}
     */
    List<Attribute> findAllByUserId(Long userId);

    /**
     * Attribute의 ID와 User Id로 Attribute를 조회한다.
     * @param id 속성ID
     * @param userId User ID
     * @return 생성된 {@link Attribute} 객체
     */
    Optional<Attribute> findByIdAndUserId(Long id, Long userId);

    /**
     * 속성의 위치(루트/자식)에 상관없이 최상위 부모(Entity/Relationship)의 ID를 찾는다.
     * 1. 현재 속성에 owner_id가 있으면 즉시 반환.
     * 2. 없으면 parent_attribute_id를 따라 최상위 루트까지 재귀적으로 탐색.
     */
    @Query(value =
            "WITH RECURSIVE search_root AS (" +
                    "    SELECT id, parent_attribute_id, owner_id, 1 as depth " +
                    "    FROM attribute_element " +
                    "    WHERE id = :attrId " +
                    "    UNION ALL " +
                    "    SELECT a.id, a.parent_attribute_id, a.owner_id, sr.depth + 1 " +
                    "    FROM attribute_element a " +
                    "    INNER JOIN search_root sr ON a.id = sr.parent_attribute_id " +
                    "    WHERE sr.owner_id IS NULL" +
                    ") " +
                    "SELECT owner_id FROM search_root WHERE owner_id IS NOT NULL ORDER BY depth DESC LIMIT 1",
            nativeQuery = true)
    Optional<Long> findRootOwnerId(@Param("attrId") Long attrId);

    /**
     * Attribute 단독으로 가져오는 메서드
     * @param name
     * @param userId
     * @return
     */
    @Deprecated
    // 서로 다른 entityType 내부에 동일한 이름의 attribute가 존재할 수 있으므로 업데이트 필요
    Optional<Attribute> findByNameAndUserId(String name, Long userId);
}
