package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramNodeJpaEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaErdDiagramNodeRepository
        extends JpaRepository<ErdDiagramNodeJpaEntity, Long> {

    List<ErdDiagramNodeJpaEntity> findAllByErdDiagramId(Long erdDiagramId);

    Optional<ErdDiagramNodeJpaEntity> findByErdDiagramIdAndNodeId(
            Long erdDiagramId,
            String nodeId
    );

    List<ErdDiagramNodeJpaEntity> findAllByErdDiagramIdAndNodeIdIn(
            Long erdDiagramId,
            Collection<String> nodeIds
    );

    void deleteAllByErdDiagramId(Long erdDiagramId);

    void deleteByErdDiagramIdAndNodeIdIn(
            Long erdDiagramId,
            Collection<String> nodeIds
    );
}
