package com.example.ERD_generator.diagram.repository;

import java.util.Optional;

import com.example.ERD_generator.diagram.domain.RelationalDiagram;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RelationalDiagramRepository extends JpaRepository<RelationalDiagram, Long> {
    Optional<RelationalDiagram> findByWorkspaceId(Long workspaceId);
}
