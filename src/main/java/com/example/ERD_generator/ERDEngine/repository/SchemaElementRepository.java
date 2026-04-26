package com.example.ERD_generator.ERDEngine.repository;


import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchemaElementRepository extends JpaRepository<SchemaElement, Long> {

    Optional<SchemaElement> findByIdAndWorkspaceId(Long id, Long workspaceId);
    Optional<SchemaElement> findByNameAndWorkspaceId(String name, Long workspaceId);
}
