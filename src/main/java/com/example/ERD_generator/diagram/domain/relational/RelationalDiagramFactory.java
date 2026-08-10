package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramFactory;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Objects;

@Component
public class RelationalDiagramFactory
        implements DiagramFactory<RelationalDiagram> {

    private final RelationalNodeStylePolicy stylePolicy;

    public RelationalDiagramFactory(
            RelationalNodeStylePolicy stylePolicy
    ) {
        this.stylePolicy =
                Objects.requireNonNull(stylePolicy);
    }

    @Override
    public RelationalDiagram create(
            Long workspaceId
    ) {
        Objects.requireNonNull(workspaceId);

        RelationalDiagramGraph graph =
                new RelationalDiagramGraph(
                        new ArrayList<>(),
                        new ArrayList<>(),
                        stylePolicy
                );

        return new RelationalDiagram(
                workspaceId,
                graph
        );
    }
}