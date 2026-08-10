package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramPersistenceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JpaWorkSpaceDiagramRepository extends JpaRepository<DiagramJpaEntity, Long> {

    Optional<DiagramJpaEntity> findByWorkspaceIdAndDiagramType(
            Long workspaceId,
            DiagramPersistenceType diagramType
    );
}
