package com.example.ERD_generator.diagram;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErdDiagramRepository extends JpaRepository<ErdDiagram, Long> {
    Optional<ErdDiagram> findByWorkspace_Id(Long workspaceId);
}
