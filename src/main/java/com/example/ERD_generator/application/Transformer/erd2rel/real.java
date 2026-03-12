package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.Transformer;

public class real implements Transformer<SchemaElement, RelationalMappingResult> {

    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;
    private RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;


    @Override
    public RelationalMappingResult transform(SchemaElement source, RelationalMappingResult mappingResult) {
        if (source instanceof EntityType e) {
            mappingResult.add(entityTypeToRelationalConverter.convert(e));
        }
        else if (source instanceof RelationshipType r) {
            mappingResult.add(relationshipTypeToRelationalConverter.convert(r));
        }
        else
            throw new IllegalArgumentException("Unsupported source type: " + source.getClass());
        return mappingResult;
    }
}
