package com.example.ERD_generator.diagram.repository;

import java.util.Optional;

import com.example.ERD_generator.diagram.domain.ErdDiagram;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErdDiagramRepository extends JpaRepository<ErdDiagram, Long> {
    Optional<ErdDiagram> findByWorkspaceId(Long workspaceId);
}
