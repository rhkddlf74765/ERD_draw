package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;

public record RelationalNodeStyleChanged(
        String nodeId,
        DiagramNodeStyleView style
) {
}
