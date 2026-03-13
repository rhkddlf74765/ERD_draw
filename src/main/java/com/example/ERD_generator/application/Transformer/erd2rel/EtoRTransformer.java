package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.Transformer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EtoRTransformer implements Transformer<SchemaElement, RelationalDraft> {

    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;
    private RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;

    /**
     * {@link SchemaElement}를 Relational Model 매핑을 위한 객체로 변환하여 {@link RelationalDraft}에 저장한다.
     * <p><주의 사항></p>
     * <li>단독 {@linkplain  "Attribute"}는 변환 불가능
     * @param source {@link SchemaElement}
     * @return {@link RelationalDraft} 객체
     */
    @Override
    public RelationalDraft transform(SchemaElement source) {

        RelationalDraft mappingResult = new RelationalDraft();

        if (source instanceof EntityType e) {
            mappingResult.addAll(entityTypeToRelationalConverter.convert(e));
        }
        else if (source instanceof RelationshipType r) {
            mappingResult.addAll(relationshipTypeToRelationalConverter.convert(r));
        }
        else
            throw new IllegalArgumentException("Unsupported source type: " + source.getClass());
        return mappingResult;
    }
}
