package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.relationalModel.repository.RelationalCleanupRepository;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkspaceRelationalModelGenerationService {

    private final SchemaElementRepository schemaElementRepository;
    private final RelationalCleanupRepository relationalCleanupRepository;
    private final EtoRTransformer etoRTransformer;

    @Transactional
    public void regenerate(Long workspaceId) {
        clearCurrentRelationalModel(workspaceId);

        List<SchemaElement> schemaElements = schemaElementRepository.findAllByWorkspaceId(workspaceId)
                .stream()
                .filter(this::isMappableRootElement)
                .sorted(mappingOrder())
                .toList();

        for (SchemaElement schemaElement : schemaElements) {
            etoRTransformer.transform(schemaElement, workspaceId);
        }
    }

    private void clearCurrentRelationalModel(Long workspaceId) {
        relationalCleanupRepository.deleteForeignKeyMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deletePrimaryKeyMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteCompositeMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteColumnConstraintsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteForeignKeyGroupsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deletePrimaryKeyGroupsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteCompositeGroupsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteColumnsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteTablesByWorkspaceId(workspaceId);
    }

    private boolean isMappableRootElement(SchemaElement schemaElement) {
        return schemaElement instanceof EntityType
                || schemaElement instanceof RelationshipType;
    }

    private Comparator<SchemaElement> mappingOrder() {
        return Comparator
                .comparingInt(this::mappingPriority)
                .thenComparing(SchemaElement::getId);
    }

    private int mappingPriority(SchemaElement schemaElement) {
        if (schemaElement instanceof EntityType) {
            return 0;
        }
        if (schemaElement instanceof RelationshipType) {
            return 1;
        }
        return 2;
    }
}
