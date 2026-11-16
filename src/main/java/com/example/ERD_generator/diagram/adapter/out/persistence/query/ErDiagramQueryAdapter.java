package com.example.ERD_generator.diagram.adapter.out.persistence.query;

import com.example.ERD_generator.diagram.application.port.out.ErDiagramQueryPort;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ErDiagramQueryAdapter implements ErDiagramQueryPort {

    private final ErDiagramRepository repository;

    public ErDiagramQueryAdapter(ErDiagramRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public Optional<DiagramView> findByWorkspaceId(Long workspaceId) {
        Objects.requireNonNull(workspaceId);

        return repository.findViewByWorkspaceId(workspaceId);
    }
}
