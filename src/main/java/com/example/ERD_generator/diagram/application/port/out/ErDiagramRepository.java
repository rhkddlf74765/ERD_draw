package com.example.ERD_generator.diagram.application.port.out;

import com.example.ERD_generator.diagram.domain.erd.ErDiagram;

import java.util.Optional;

public interface ErDiagramRepository {

    Optional<ErDiagram> findByWorkspaceId(
            Long workspaceId
    );

    void save(
            ErDiagram diagram
    );
}