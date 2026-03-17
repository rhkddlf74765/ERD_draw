package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.converter.PolicyInformedConverter;
import com.example.ERD_generator.application.policy.MappingPolicyPackage;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;


public class AttributeToRelationalConverter implements PolicyInformedConverter<AttributeConversionInput, RelationalMappingBlueprint, MappingPolicyPackage> {

    /**
     * Attribute를 Relational model로 변환한다.
     * @param input {@link Attribute}를 감싸는 값 객체
     * @return
     * <ol>
     * <li>{@link CompositeAttribute}: 자식 속성 조회, 컬럼 생성
     * <li>{@link MultiAttribute}: 테이블, KeySpec 생성
     * <li>{@link SingleAttribute}: 컬럼 생성
     * </ol>
     */
    @Override
    public RelationalMappingBlueprint convert(AttributeConversionInput input, MappingPolicyPackage userPolicy) {


        // Extract data in VO
        Long userId = input.userId();
        Attribute attr = input.attribute();
        String ownerSchemaName = input.ownerName();

        RelationalMappingBlueprint result = new RelationalMappingBlueprint(userId);

        // MultiValued일 경우 새로운 테이블 생성
        // 테이블을 생성하기만 할 뿐 테이블 내부에 컬럼을 추가하는 작업은 하지 않는다.
        if (attr instanceof MultiAttribute multiAttr) {

            // 테이블 이름 = "부모 스키마 이름+속성의 이름"
            String junctionTableName = ownerSchemaName+"_"+multiAttr.getName();
            SchemaTableSpec junctionTableSpec = new SchemaTableSpec(junctionTableName, SchemaTableSpec.TableOrigin.JUNCTION);

            // create column
            SchemaColumn junctionColumn = new SchemaColumn(multiAttr.getName(), multiAttr.getDataType());
            SchemaColumnSpec columnSpec = new SchemaColumnSpec(junctionColumn, ownerSchemaName);

            // constraints는 동일하게 붙여줌
            multiAttr.getConstraints()
                    .forEach(junctionColumn::addConstraint);

            // FK-PK 관계 생성
            KeySpec keySpec = KeySpecFactory.createForMultiAttribute(ownerSchemaName, junctionTableName);

            // 생성된 테이블, 컬럼과 관계 저장
            result.addTableSpec(junctionTableSpec);
            result.addKeySpec(keySpec);
            result.addColumnSpec(columnSpec);
        }
        else if (attr instanceof CompositeAttribute compAttr) {
            compAttr.getChildAttributes()
                    .forEach(child -> {
                        AttributeConversionInput childInput = new AttributeConversionInput(null, child, userId);
                        result.addAll(this.convert(childInput, userPolicy));
                    });
        }
        // 테이블의 컬럼으로 연결하는 것은 caller의 역할
        // callee는 단순히 컬럼을 생성하기만 한다.
        else if (attr instanceof SingleAttribute singleAttr) {
            SchemaColumn schemaColumn = new SchemaColumn(singleAttr.getName(), singleAttr.getDataType());
            singleAttr.getConstraints()
                    .forEach(schemaColumn::addConstraint);

            SchemaColumnSpec columnSpec = new SchemaColumnSpec(schemaColumn, ownerSchemaName);
            result.addColumnSpec(columnSpec);
        }
        else
            throw new IllegalArgumentException("Unsupported attribute type: " + attr.getClass());

        return result;
    }
}
