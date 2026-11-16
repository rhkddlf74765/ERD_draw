package com.example.ERD_generator.relationalModel.state;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalModelStateService {

    private final RelationalModelStateRepository repository;

    @Transactional
    public RelationalModelState getOrCreate(Long workspaceId) {
        return repository.findById(workspaceId)
                .orElseGet(() -> repository.save(new RelationalModelState(workspaceId)));
    }
}
