package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.RelationalDiagramJpaEntity;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.application.port.out.RelationalDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalTableNodeView;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RelationalDiagramRepositoryAdapter implements RelationalDiagramRepository {

    private final JpaRelationalDiagramRepository repository;
    private final ObjectMapper objectMapper;

    public RelationalDiagramRepositoryAdapter(
            JpaRelationalDiagramRepository repository,
            ObjectMapper objectMapper
    ) {
        this.repository = Objects.requireNonNull(repository);
        this.objectMapper = Objects.requireNonNull(objectMapper);
    }

    @Override
    public Optional<RelationalDiagramView> findByWorkspaceIdAndSourceVersion(
            Long workspaceId,
            long relationalModelVersion
    ) {
        Objects.requireNonNull(workspaceId);

        return repository.findByWorkspaceId(workspaceId)
                .filter(entity -> entity.getSourceRelationalModelVersion() == relationalModelVersion)
                .map(this::readView);
    }

    @Override
    public void save(
            Long workspaceId,
            long relationalModelVersion,
            RelationalDiagramView diagramView
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(diagramView);

        JsonNode document = writeDocument(diagramView);
        LocalDateTime now = LocalDateTime.now();

        Optional<RelationalDiagramJpaEntity> existing =
                repository.findByWorkspaceId(workspaceId);

        if (existing.isPresent()) {
            RelationalDiagramJpaEntity entity = existing.get();
            entity.updateDocument(
                    document,
                    relationalModelVersion,
                    diagramView.viewport(),
                    now
            );
            repository.save(entity);
            return;
        }

        repository.save(
                new RelationalDiagramJpaEntity(
                        workspaceId,
                        relationalModelVersion,
                        document,
                        diagramView.viewport(),
                        now
                )
        );
    }

    @Override
    public NodeMoved moveNode(Long workspaceId, NodePositionChange change) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(change);

        RelationalDiagramJpaEntity entity = requireEntity(workspaceId);
        RelationalDiagramView view = readView(entity);
        RelationalDiagramView changed = replaceNode(
                view,
                moveNode(view, change)
        );

        entity.updateDocument(writeDocument(changed), LocalDateTime.now());
        repository.save(entity);

        return NodeMoved.from(change);
    }

    @Override
    public RelationalNodeStyleChanged changeNodeStyle(
            Long workspaceId,
            RelationalNodeStyleChange change
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(change);

        RelationalDiagramJpaEntity entity = requireEntity(workspaceId);
        RelationalDiagramView view = readView(entity);
        RelationalTableNodeView current = requireNode(view, change.nodeId().value());

        RelationalTableNodeView changedNode = new RelationalTableNodeView(
                current.id(),
                current.name(),
                current.x(),
                current.y(),
                current.type(),
                change.style(),
                current.columns()
        );

        RelationalDiagramView changed = replaceNode(view, changedNode);
        entity.updateDocument(writeDocument(changed), LocalDateTime.now());
        repository.save(entity);

        return new RelationalNodeStyleChanged(
                change.nodeId().value(),
                change.style()
        );
    }

    @Override
    public DiagramViewportChanged changeViewport(Long workspaceId, DiagramViewportChange change) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(change);

        RelationalDiagramJpaEntity entity = requireEntity(workspaceId);
        DiagramViewportView viewport = entity.changeViewport(
                change.x(),
                change.y(),
                change.width(),
                change.height(),
                LocalDateTime.now()
        );

        RelationalDiagramView view = readView(entity);
        RelationalDiagramView changed = new RelationalDiagramView(
                view.nodes(),
                view.edges(),
                viewport
        );

        entity.updateDocument(writeDocument(changed), LocalDateTime.now());
        repository.save(entity);

        return new DiagramViewportChanged(viewport);
    }

    private RelationalDiagramJpaEntity requireEntity(Long workspaceId) {
        return repository.findByWorkspaceId(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Relational diagram not found: " + workspaceId
                ));
    }

    private RelationalTableNodeView moveNode(
            RelationalDiagramView view,
            NodePositionChange change
    ) {
        RelationalTableNodeView current = requireNode(view, change.nodeId().value());

        return new RelationalTableNodeView(
                current.id(),
                current.name(),
                change.position().x(),
                change.position().y(),
                current.type(),
                current.style(),
                current.columns()
        );
    }

    private RelationalTableNodeView requireNode(RelationalDiagramView view, String nodeId) {
        return view.nodes()
                .stream()
                .filter(node -> Objects.equals(node.id(), nodeId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Relational diagram node not found: " + nodeId
                ));
    }

    private RelationalDiagramView replaceNode(
            RelationalDiagramView view,
            RelationalTableNodeView changedNode
    ) {
        List<RelationalTableNodeView> nodes = new ArrayList<>(view.nodes().size());

        for (RelationalTableNodeView node : view.nodes()) {
            if (Objects.equals(node.id(), changedNode.id())) {
                nodes.add(changedNode);
                continue;
            }

            nodes.add(node);
        }

        return new RelationalDiagramView(
                nodes,
                view.edges(),
                view.viewport()
        );
    }

    private JsonNode writeDocument(RelationalDiagramView diagramView) {
        try {
            return objectMapper.valueToTree(diagramView);
        }
        catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Failed to serialize relational diagram.",
                    e
            );
        }
    }

    private RelationalDiagramView readView(RelationalDiagramJpaEntity entity) {
        RelationalDiagramView document = readDocument(entity.getDocument());

        return new RelationalDiagramView(
                document.nodes(),
                document.edges(),
                entity.viewport()
        );
    }

    private RelationalDiagramView readDocument(JsonNode json) {
        try {
            return objectMapper.treeToValue(json, RelationalDiagramView.class);
        }
        catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to deserialize relational diagram.",
                    e
            );
        }
    }
}
