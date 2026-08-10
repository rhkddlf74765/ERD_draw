package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.diagram.application.port.in.ErDiagramQueryUseCase;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramQueryPort;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;

import java.util.Objects;

public class ErDiagramQueryService implements ErDiagramQueryUseCase {

    private final ErDiagramQueryPort queryPort;

    public ErDiagramQueryService(
            ErDiagramQueryPort queryPort
    ) {
        this.queryPort =
                Objects.requireNonNull(queryPort);
    }

    @Override
    public DiagramView getDiagram(
            Long workspaceId
    ) {
        Objects.requireNonNull(workspaceId);

        return queryPort
                .findByWorkspaceId(
                        workspaceId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "ER diagram not found: "
                                        + workspaceId
                        )
                );
    }
}
