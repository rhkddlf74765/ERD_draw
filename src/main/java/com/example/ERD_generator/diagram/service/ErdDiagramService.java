package com.example.ERD_generator.diagram.service;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.diagram.DiagramMutationResult;
import com.example.ERD_generator.diagram.ErdDiagramBuilder;
import com.example.ERD_generator.diagram.ErdDiagramSynchronizer;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.diagram.repository.ErdDiagramRepository;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ErdDiagramService {

    private final WorkSpaceRepository workSpaceRepository;
    private final ErdDiagramRepository erdDiagramRepository;
    private final SchemaElementRepository schemaElementRepository;
    private final ErdDiagramBuilder erdDiagramBuilder;
    private final ErdDiagramSynchronizer erdDiagramSynchronizer;

    @Transactional
    public DiagramData buildAndStore(Long workspaceId) {
        DiagramData diagramData = buildDiagramData(workspaceId);
        loadErdDiagram(workspaceId).recalculate(diagramData);
        return diagramData;
    }

    @Transactional
    @MeasureExecutionTime
    public DiagramMutationResult applyMutation(Long workspaceId, Collection<Long> requestedUpsertElementIds, Collection<Long> removedElementIds) {
        return erdDiagramSynchronizer.applyMutation(workspaceId, requestedUpsertElementIds, removedElementIds);
    }

    @Transactional(readOnly = true)
    public DiagramData readStoredDiagram(Long workspaceId) {
        DiagramData diagramData = loadErdDiagram(workspaceId).getDiagramData();
        return diagramData == null ? DiagramData.empty() : diagramData;
    }

    @Transactional
    public void createNode(Long workspaceId, DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement ERD node creation");
    }

    @Transactional
    public void updateNode(Long workspaceId, String nodeId, DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement ERD node update");
    }

    @Transactional
    public void deleteNode(Long workspaceId, String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement ERD node deletion");
    }

    private ErdDiagram loadErdDiagram(Long workspaceId) {
        assertWorkspaceExists(workspaceId);
        return erdDiagramRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> erdDiagramRepository.save(ErdDiagram.create(workspaceId)));
    }

    private void assertWorkspaceExists(Long workspaceId) {
        if (!workSpaceRepository.existsById(workspaceId)) {
            throw new IllegalArgumentException("workspace not found");
        }
    }

    private DiagramData buildDiagramData(Long workspaceId) {
        List<SchemaElement> elements = schemaElementRepository.findAllByWorkspaceId(workspaceId).stream()
                .sorted(Comparator.comparingLong(SchemaElement::getId))
                .toList();

        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();

        for (int order = 0; order < elements.size(); order++) {
            DiagramData diagramData = erdDiagramBuilder.build(elements.get(order), order);
            nodes.addAll(diagramData.getNodes());
            edges.addAll(diagramData.getEdges());
        }

        return new DiagramData(nodes, edges);
    }
}
