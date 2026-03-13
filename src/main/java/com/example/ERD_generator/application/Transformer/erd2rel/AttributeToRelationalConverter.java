package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;

import java.util.List;


public class AttributeToRelationalConverter implements BaseConverter<AttributeConversionInput, RelationalDraft> {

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
    public RelationalDraft convert(AttributeConversionInput input) {

        RelationalDraft result = new RelationalDraft();

        // Extract data in VO
        Attribute attr = input.attribute();
        String ownerSchemaName = input.ownerName();

        // MultiValued일 경우 새로운 테이블 생성
        // 테이블을 생성하기만 할 뿐 테이블 내부에 컬럼을 추가하는 작업은 하지 않는다.
        if (attr instanceof MultiAttribute multiAttr) {

            // 테이블 이름 = "부모 스키마 이름+속성의 이름"
            String junctionTableName = ownerSchemaName+"_"+multiAttr.getName();
            SchemaTable junctionTable = new SchemaTable(junctionTableName, multiAttr.getUserId());

            // create column
            SchemaColumn junctionColumn = new SchemaColumn(multiAttr.getName(), multiAttr.getDataType());
            SchemaColumnSpec column = new SchemaColumnSpec(junctionColumn, ownerSchemaName);

            // constraints는 동일하게 붙여줌
            multiAttr.getConstraints()
                    .forEach(junctionColumn::addConstraint);

            // FK-PK 관계 생성
            KeySpec keySpec = KeySpecFactory.createForMultiAttribute(ownerSchemaName, junctionTableName);

            // 생성된 테이블, 컬럼과 관계 저장
            result.addTable(junctionTable);
            result.addKeySpec(keySpec);
            result.addColumn(column);
        }
        else if (attr instanceof CompositeAttribute compAttr) {
            compAttr.getChildAttributes()
                    .forEach(child -> {
                        AttributeConversionInput childInput = new AttributeConversionInput(null, child);
                        result.addAll(this.convert(childInput));
                    });
        }
        // 테이블의 컬럼으로 연결하는 것은 caller의 역할
        // callee는 단순히 컬럼을 생성하기만 한다.
        else if (attr instanceof SingleAttribute singleAttr) {
            SchemaColumn schemaColumn = new SchemaColumn(singleAttr.getName(), singleAttr.getDataType());
            singleAttr.getConstraints()
                    .forEach(schemaColumn::addConstraint);

            SchemaColumnSpec column = new SchemaColumnSpec(schemaColumn, ownerSchemaName);
            result.addColumn(column);
        }
        else
            throw new IllegalArgumentException("Unsupported attribute type: " + attr.getClass());

        return result;
    }
}
