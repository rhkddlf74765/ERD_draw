package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.RelationalDiagramJpaEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaRelationalDiagramRepository
        extends JpaRepository<RelationalDiagramJpaEntity, Long> {

    Optional<RelationalDiagramJpaEntity> findByWorkspaceId(Long workspaceId);
}
