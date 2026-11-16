package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramEdgeJpaEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaErdDiagramEdgeRepository
        extends JpaRepository<ErdDiagramEdgeJpaEntity, Long> {

    List<ErdDiagramEdgeJpaEntity> findAllByErdDiagramId(Long erdDiagramId);

    void deleteAllByErdDiagramId(Long erdDiagramId);

    void deleteByErdDiagramIdAndEdgeIdIn(
            Long erdDiagramId,
            Collection<String> edgeIds
    );
}
