package com.example.ERD_generator.application.Transformer.erd2rel.converter;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.AttributeConversionInput;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Relational model에서 사용할 수 있도록 {@link EntityType}을 변환한다.
 * <p>{@link EntityType} 내부에서 {@link  com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute MultiAttribute}를
 * 가질 수 있다. 이 경우 생성된 {@link SchemaTable}의 내부에 {@link SchemaColumn SchemaColumn}으로
 * 저장되는 것이 아닌 새로운 테이블을 생성해야 하므로 {@link SchemaTable}로 변환하는 것이 아닌 {@link RelationalMappingBlueprint}로 변환하도록 한다.
 */
@Component
@RequiredArgsConstructor
public class EntityTypeToRelationalConverter implements RelationalConverter<MappingRequest<EntityType>, RelationalMappingBlueprint> {

    /**
     * EntityType이 내부적으로 저장하고 있는 Attribute들에 대해서도 연쇄적으로 변환해준다.
     */
    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link EntityType}을 {@link SchemaTable}로 변환
     * @param request {@link MappingRequest}
     * @return {@link SchemaTable}
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<EntityType> request) {

        RelationalMappingBlueprint result = new RelationalMappingBlueprint(request.workspaceId());
        fill(request, result);
        return result;
    }

    @Override
    public void fill(MappingRequest<EntityType> request, RelationalMappingBlueprint result) {
        EntityType source = request.source();

        // 새로운 테이블 생성을 위한 tableSpec 생성
        result.addTableSpec(new SchemaTableSpec(source.getName(), SchemaTableSpec.TableOrigin.GENERAL));

        // 컬럼 생성을 위한 ColumnSpec 생성
        source.getAttributes().forEach(a -> {
            AttributeConversionInput input = new AttributeConversionInput(source.getName(), a, request.workspaceId());
            attributeToRelationalConverter.fill(input, result);
        });
    }
}
