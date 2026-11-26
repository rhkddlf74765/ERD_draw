package com.example.ERD_generator.ERDEngine.repository;


import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SchemaElementRepository extends JpaRepository<SchemaElement, Long> {

    Optional<SchemaElement> findByIdAndWorkspaceId(Long id, Long workspaceId);
    Optional<SchemaElement> findByNameAndWorkspaceId(String name, Long workspaceId);
    List<SchemaElement> findAllByWorkspaceId(Long workspaceId);
    @Query("""
            select schemaElement.id
            from SchemaElement schemaElement
            where schemaElement.workspaceId = :workspaceId
            """)
    List<Long> findAllIdsByWorkspaceId(@Param("workspaceId") Long workspaceId);
    @Query("""
            select schemaElement
            from SchemaElement schemaElement
            where schemaElement.workspaceId = :workspaceId
              and schemaElement.id in :ids
            """)
    List<SchemaElement> findAllByWorkspaceIdAndIdIn(
            @Param("workspaceId") Long workspaceId,
            @Param("ids") Collection<Long> ids
    );
    boolean existsByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * 같은 작업 공간에서 주어진 종류의 요소 중 이름이 같은 것이 있는지 확인한다.
     *
     * @param name 요소 이름
     * @param workspaceId 작업 공간 id
     * @param entryTypes 검사할 요소 종류
     * @return 이름이 같은 요소가 있으면 true
     */
    boolean existsByNameAndWorkspaceIdAndEntryTypeIn(String name, Long workspaceId, Collection<EntryType> entryTypes);

    /**
     * 같은 작업 공간에 이름이 같은 엔티티나 관계가 있는지 확인한다.
     * 엔티티와 관계는 둘 다 관계형 모델에서 테이블 이름이 될 수 있으므로 이름을 함께 검사한다.
     * 속성 이름은 엔티티마다 겹쳐도 되므로 제외한다.
     *
     * @param name 엔티티 또는 관계 이름
     * @param workspaceId 작업 공간 id
     * @return 이름이 같은 엔티티나 관계가 있으면 true
     */
    default boolean existsEntityOrRelationshipName(String name, Long workspaceId) {
        return existsByNameAndWorkspaceIdAndEntryTypeIn(
                name,
                workspaceId,
                List.of(EntryType.ENTITY, EntryType.RELATIONSHIP)
        );
    }
}
