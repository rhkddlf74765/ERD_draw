package com.example.ERD_generator.relationalModel.state;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SchemaModelStateService {

    private final SchemaModelStateRepository repository;

    @Transactional(readOnly = true)
    public long currentVersion(Long workspaceId) {
        return repository.findById(workspaceId)
                .map(SchemaModelState::getSchemaVersion)
                .orElse(0L);
    }

    @Transactional
    public void markChanged(Long workspaceId) {
        SchemaModelState state = repository.findById(workspaceId)
                .orElseGet(() -> new SchemaModelState(workspaceId));

        state.markChanged();
        repository.save(state);
    }
}
