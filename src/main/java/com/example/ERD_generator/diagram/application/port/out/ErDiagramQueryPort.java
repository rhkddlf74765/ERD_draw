package com.example.ERD_generator.diagram.application.port.out;

import com.example.ERD_generator.diagram.domain.common.view.DiagramView;

import java.util.Optional;

public interface ErDiagramQueryPort {

    Optional<DiagramView> findByWorkspaceId(Long workspaceId);

}
