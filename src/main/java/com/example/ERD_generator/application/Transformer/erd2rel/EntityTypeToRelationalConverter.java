package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.RequiredArgsConstructor;

/**
 * Relational model에서 사용할 수 있도록 {@link EntityType}을 변환한다.
 * <p>{@link EntityType} 내부에서 {@link  com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute MultiAttribute}를
 * 가질 수 있다. 이 경우 생성된 {@link SchemaTable}의 내부에 {@link com.example.ERD_generator.relationalModel.domain.SchemaColumn SchemaColumn}으로
 * 저장되는 것이 아닌 새로운 테이블을 생성해야 하므로 {@link SchemaTable}로 변환하는 것이 아닌 {@link RelationalDraft}로 변환하도록 한다.
 */
@RequiredArgsConstructor
public class EntityTypeToRelationalConverter implements SchemaElementConverter<EntityType, RelationalDraft> {

    /**
     * EntityType이 내부적으로 저장하고 있는 Attribute들에 대해서도 연쇄적으로 변환해준다.
     */
    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link EntityType}을 {@link SchemaTable}로 변환
     * @param source {@link EntityType}
     * @return {@link SchemaTable}
     */
    @Override
    public RelationalDraft convert(EntityType source) {

        RelationalDraft result = new RelationalDraft();

        // create table
        SchemaTable target = new SchemaTable(
                source.getName(),
                source.getUserId()
        );

        // create column
        source.getAttributes()
                .forEach(a -> {
                    AttributeConversionInput context = new AttributeConversionInput(target.getTableName(), a);
                    result.addAll(attributeToRelationalConverter.convert(context));
                });

        // add table to result
        result.addTable(target);
        return result;
    }
}
