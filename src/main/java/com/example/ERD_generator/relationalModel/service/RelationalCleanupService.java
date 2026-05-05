package com.example.ERD_generator.relationalModel.service;

import com.example.ERD_generator.relationalModel.repository.RelationalCleanupRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalCleanupService {

    private final RelationalCleanupRepository relationalCleanupRepository;
    private final EntityManager entityManager;

    @Transactional
    public void clearWorkspaceRelationalModel(Long workspaceId) {
        relationalCleanupRepository.deleteForeignKeyMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deletePrimaryKeyMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteCompositeMembersByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteColumnConstraintsByWorkspaceId(workspaceId);

        relationalCleanupRepository.deleteForeignKeyGroupsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deletePrimaryKeyGroupsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteCompositeGroupsByWorkspaceId(workspaceId);

        relationalCleanupRepository.deleteColumnsByWorkspaceId(workspaceId);
        relationalCleanupRepository.deleteTablesByWorkspaceId(workspaceId);

        entityManager.flush();
        entityManager.clear();
    }
}
