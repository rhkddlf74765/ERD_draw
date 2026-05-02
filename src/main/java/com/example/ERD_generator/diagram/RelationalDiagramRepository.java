package com.example.ERD_generator.diagram;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RelationalDiagramRepository extends JpaRepository<RelationalDiagram, Long> {
    Optional<RelationalDiagram> findByWorkspace_Id(Long workspaceId);
}
