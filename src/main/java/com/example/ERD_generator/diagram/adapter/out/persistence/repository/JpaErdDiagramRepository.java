package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramJpaEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaErdDiagramRepository
        extends JpaRepository<ErdDiagramJpaEntity, Long> {

    Optional<ErdDiagramJpaEntity> findByWorkspaceId(Long workspaceId);
}
