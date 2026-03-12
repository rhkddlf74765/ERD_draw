package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;



public class AttributeToRelationalConverter implements BaseConverter<AttributeConversionInput, RelationalMappingResult> {

    @Override
    public RelationalMappingResult convert(AttributeConversionInput input) {

        RelationalMappingResult result = new RelationalMappingResult();

        // Extract data in VO
        Attribute attr = input.attribute();
        String ownerSchemaName = input.ownerName();

        // MultiValued일 경우 새로운 테이블 생성
        if (attr instanceof MultiAttribute multiAttr) {

            // 테이블 이름 = "부모 스키마 이름+속성의 이름"
            String tableName = ownerSchemaName+"_"+multiAttr.getName();
            SchemaTable junctionTable = new SchemaTable(tableName, multiAttr.getUserId());

            // create column
            SchemaColumn junctionColumn = new SchemaColumn(multiAttr.getName(), multiAttr.getDataType());

            // constraints는 동일하게 붙여줌
            multiAttr.getConstraints()
                    .forEach(junctionColumn::addConstraint);

            junctionTable.addColumn(junctionColumn);
            result.addTable(junctionTable);
        }
        else if (attr instanceof CompositeAttribute compAttr) {
            compAttr.getChildAttributes()
                    .forEach(child -> {
                        AttributeConversionInput childInput = new AttributeConversionInput(null, child);
                        result.addAll(this.convert(childInput));
                    });
        }
        else if (attr instanceof SingleAttribute singleAttr) {
            SchemaColumn column = new SchemaColumn(singleAttr.getName(), singleAttr.getDataType());
            singleAttr.getConstraints()
                    .forEach(column::addConstraint);
            result.addColumn(column);
        }
        else
            throw new IllegalArgumentException("Unsupported attribute type: " + attr.getClass());

        return result;
    }
}
