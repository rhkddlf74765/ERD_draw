package com.example.ERD_generator.diagram.application.port.in;

import com.example.ERD_generator.diagram.domain.common.view.DiagramView;

public interface ErDiagramQueryUseCase {

    DiagramView getDiagram(Long workspaceId);
}
