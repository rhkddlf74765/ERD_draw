package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramTypeStyleJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaErdDiagramTypeStyleRepository
        extends JpaRepository<ErdDiagramTypeStyleJpaEntity, Long> {

    List<ErdDiagramTypeStyleJpaEntity> findAllByErdDiagramId(Long erdDiagramId);

    void deleteAllByErdDiagramId(Long erdDiagramId);
}
