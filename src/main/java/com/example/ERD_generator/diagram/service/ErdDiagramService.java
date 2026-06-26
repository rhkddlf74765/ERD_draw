package com.example.ERD_generator.diagram.service;

import com.example.ERD_generator.diagram.DiagramMutationResult;
import com.example.ERD_generator.diagram.ErdDiagramBuilder;
import com.example.ERD_generator.diagram.ErdDiagramSynchronizer;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.diagram.repository.ErdDiagramRepository;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ErdDiagramService {

    private final WorkSpaceRepository workSpaceRepository;
    private final ErdDiagramRepository erdDiagramRepository;
    private final ErdDiagramBuilder erdDiagramBuilder;
    private final ErdDiagramSynchronizer erdDiagramSynchronizer;

    @Transactional
    public DiagramData buildAndStore(Long workspaceId) {
        DiagramData diagramData = erdDiagramBuilder.build(workspaceId);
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
}
