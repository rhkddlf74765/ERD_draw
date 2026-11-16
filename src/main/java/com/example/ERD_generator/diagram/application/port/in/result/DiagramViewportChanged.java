package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;

public record DiagramViewportChanged(
        DiagramViewportView viewport
) {
}
