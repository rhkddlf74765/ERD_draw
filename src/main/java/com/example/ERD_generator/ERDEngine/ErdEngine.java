package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.cascade.CascadeTargetResolver;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.command.DeleteSchemaCommand;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.create.SchemaElementCreator;
import com.example.ERD_generator.ERDEngine.delete.SchemaElementDeleter;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.update.SchemaElementUpdater;
import com.example.ERD_generator.ERDEngine.result.SchemaCreateResult;
import com.example.ERD_generator.ERDEngine.result.SchemaDeleteResult;
import com.example.ERD_generator.ERDEngine.result.SchemaUpdateResult;
import jakarta.transaction.Transactional;
import java.util.HashSet;
import java.util.Set;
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
    public SchemaCreateResult create(CreateSchemaCommand command) {
        return creator.create(command);
    }

    @Transactional
    public SchemaUpdateResult update(UpdateSchemaCommand command) {
        return updater.update(command);
    }

    @Transactional
    public SchemaDeleteResult delete(DeleteSchemaCommand command) {
        return deleter.delete(command);
    }

    public SchemaElement getEntry(Long entryId) {
        return schemaElementReader.getSchemaElement(entryId);
    }

    public Set<Long> collectAffectedElementIds(Long rootElementId) {
        return new HashSet<>(cascadeTargetResolver.resolve(rootElementId));
    }
}
