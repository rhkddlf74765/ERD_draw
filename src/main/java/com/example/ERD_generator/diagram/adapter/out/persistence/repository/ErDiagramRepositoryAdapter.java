package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramPersistenceType;
import com.example.ERD_generator.diagram.adapter.out.persistence.mapper.ErDiagramPersistenceMapper;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import org.springframework.stereotype.Repository;

import java.util.Objects;
import java.util.Optional;

@Repository
public class ErDiagramRepositoryAdapter implements ErDiagramRepository {

    private final JpaWorkSpaceDiagramRepository repository;
    private final ErDiagramPersistenceMapper mapper;

    public ErDiagramRepositoryAdapter(
            JpaWorkSpaceDiagramRepository repository,
            ErDiagramPersistenceMapper mapper
    ) {
        this.repository =
                Objects.requireNonNull(repository);

        this.mapper =
                Objects.requireNonNull(mapper);
    }

    @Override
    public Optional<ErDiagram> findByWorkspaceId(
            Long workspaceId
    ) {
        Objects.requireNonNull(workspaceId);

        return repository
                .findByWorkspaceIdAndDiagramType(
                        workspaceId,
                        DiagramPersistenceType.ERD
                )
                .map(
                        mapper::toDomain
                );
    }

    @Override
    public void save(
            ErDiagram diagram
    ) {
        Objects.requireNonNull(diagram);

        Optional<DiagramJpaEntity> existing =
                repository
                        .findByWorkspaceIdAndDiagramType(
                                diagram.getWorkspaceId(),
                                DiagramPersistenceType.ERD
                        );

        if (existing.isPresent()) {

            DiagramJpaEntity entity =
                    existing.get();

            mapper.updateEntity(
                    entity,
                    diagram
            );

            repository.save(
                    entity
            );

            return;
        }

        repository.save(
                mapper.toEntity(
                        diagram
                )
        );
    }
}
