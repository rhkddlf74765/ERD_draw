package com.example.ERD_generator.ERDEngine.repository;


import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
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
}
