package com.example.ERD_generator.application.Transformer.erd2rel.converter;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.Transformer.erd2rel.KeySpecFactory;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.AttributeConversionInput;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaColumnSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AttributeToRelationalConverter implements RelationalConverter<AttributeConversionInput, RelationalMappingBlueprint> {

    @Override
    public RelationalMappingBlueprint convert(AttributeConversionInput input) {
        RelationalMappingBlueprint result = new RelationalMappingBlueprint(input.workspaceId());
        fill(input, result);
        return result;
    }

    @Override
    public void fill(AttributeConversionInput input, RelationalMappingBlueprint result) {

        // 컬럼이 추가될 테이블 이름
        String ownerSchemaName = input.ownerTableName();
        // 매핑을 위해 필요한 원본 속성
        Attribute attr = unProxy(input.attribute());
        Long workspaceId = input.workspaceId();

        if (attr instanceof MultiAttribute multi) {
            // 새로운 테이블 생성
            // junction table로 생성되기 때문에 PK 추가 필요
            String junctionTableName = ownerSchemaName+"_"+multi.getName();
            result.addTableSpec(new SchemaTableSpec(junctionTableName, SchemaTableSpec.TableOrigin.JUNCTION));

            // 새로운 컬럼 생성
            SchemaColumn col = new SchemaColumn(multi.getName(), multi.getDataType());
            // 제약 조건 추가 (Deep copy)
            addConstraintToColumn(col, multi.getConstraints());

            result.addColumnSpec(new SchemaColumnSpec(col, junctionTableName));

            result.addKeySpec(KeySpecFactory.createForMultiAttribute(ownerSchemaName, junctionTableName, multi.getName()));
        }
        else if (attr instanceof CompositeAttribute compAttr) {
            // Preorder Traversal
            compAttr.getChildAttributes().forEach(child -> {
                fill(new AttributeConversionInput(ownerSchemaName, child, workspaceId), result);
            });
        }
        else if (attr instanceof SingleAttribute singleAttr) {
            SchemaColumn col = new SchemaColumn(singleAttr.getName(), singleAttr.getDataType());

            addConstraintToColumn(col, singleAttr.getConstraints());

            result.addColumnSpec(new SchemaColumnSpec(col, ownerSchemaName));
        }
        else {
            throw new IllegalArgumentException("Unsupported attribute type: " + attr.getClass());
        }
    }

    private Attribute unProxy(Attribute attribute) {
        if (attribute == null) {
            throw new IllegalArgumentException("Attribute is null");
        }
        return (Attribute) Hibernate.unproxy(attribute);
    }

    private void addConstraintToColumn(SchemaColumn col, List<Constraint> constraints) {
        constraints.forEach(con -> {
            col.addConstraint(ConstraintFactory.createCopy(con));
        });
    }

}
