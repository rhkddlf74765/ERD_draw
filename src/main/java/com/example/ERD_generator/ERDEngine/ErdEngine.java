package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.cascade.CascadeTargetResolver;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.create.SchemaElementCreator;
import com.example.ERD_generator.ERDEngine.delete.SchemaElementDeleter;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.ERDEngine.update.SchemaElementUpdater;
import jakarta.transaction.Transactional;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ErdEngine {

    private final SchemaElementCreator creator;
    private final SchemaElementUpdater updater;
    private final SchemaElementDeleter deleter;
    private final CascadeTargetResolver cascadeTargetResolver;

    @Transactional
    public SchemaMutationResult create(CreateSchemaCommand command) {
        return creator.create(command);
    }

    @Transactional
    public SchemaMutationResult update(UpdateSchemaCommand command) {
        return updater.update(command);
    }

    /**
     * 주어진 작업 공간에서 요소들을 목록 순서대로 지운다.
     *
     * @param elementIds  지울 요소 id. 연쇄 대상 계산 결과의 순서를 따른다
     * @param workspaceId 요소들이 속한 작업 공간 id
     * @throws IllegalArgumentException 그 작업 공간에 없는 요소가 있는 경우
     */
    @Transactional
    public void deleteAllInOrder(List<Long> elementIds, Long workspaceId) {
        deleter.deleteAllInOrder(elementIds, workspaceId);
    }

    /**
     * 주어진 작업 공간에서 한 요소를 지울 때 함께 지워야 할 요소 id를 지우는 순서대로 구한다.
     *
     * @param rootElementId 지우려는 요소 id
     * @param workspaceId   요소가 속한 작업 공간 id
     * @return 함께 지울 요소 id 목록
     * @throws IllegalArgumentException 그 작업 공간에 요소가 없는 경우
     */
    public List<Long> resolveCascadeTargetElementIds(Long rootElementId, Long workspaceId) {
        return cascadeTargetResolver.resolve(rootElementId, workspaceId);
    }
}
