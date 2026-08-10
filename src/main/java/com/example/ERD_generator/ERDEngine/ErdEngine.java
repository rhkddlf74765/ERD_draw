package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.cascade.CascadeTargetResolver;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.create.SchemaElementCreator;
import com.example.ERD_generator.ERDEngine.delete.SchemaElementDeleter;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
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
    private final SchemaElementReader schemaElementReader;

    @Transactional
    public SchemaMutationResult create(CreateSchemaCommand command) {
        return creator.create(command);
    }

    @Transactional
    public SchemaMutationResult update(UpdateSchemaCommand command) {
        return updater.update(command);
    }

    @Transactional
    public void delete(Long elementId) {
        deleter.delete(elementId);
    }

    @Transactional
    public void deleteAllInOrder(List<Long> elementIds) {
        deleter.deleteAllInOrder(elementIds);
    }

    public SchemaElement getEntry(Long entryId) {
        return schemaElementReader.getSchemaElement(entryId);
    }

    public List<Long> resolveCascadeTargetElementIds(Long rootElementId) {
        return cascadeTargetResolver.resolve(rootElementId);
    }
}
