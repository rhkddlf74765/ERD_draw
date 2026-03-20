package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.converter.PolicyInformedConverter;
import com.example.ERD_generator.application.policy.MappingPolicyPackage;
import com.example.ERD_generator.application.policy.PolicyContainer;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;

@Component
public class AttributeToRelationalConverter implements PolicyInformedConverter<AttributeConversionInput, RelationalMappingBlueprint, PolicyContainer> {

    @Override
    public RelationalMappingBlueprint convert(AttributeConversionInput input, PolicyContainer policyContainer) {
        RelationalMappingBlueprint result = new RelationalMappingBlueprint(input.userId());
        fill(input, policyContainer, result);
        return result;
    }

    @Override
    public void fill(AttributeConversionInput input, PolicyContainer policy, RelationalMappingBlueprint result) {
        Attribute attr = input.attribute();
        String ownerSchemaName = input.ownerTableName();
        Long userId = input.userId();

        if (attr instanceof MultiAttribute multi) {
            String junctionTableName = ownerSchemaName+"_"+multi.getName();
            result.addTableSpec(new SchemaTableSpec(junctionTableName, SchemaTableSpec.TableOrigin.JUNCTION));

            SchemaColumn col = new SchemaColumn(multi.getName(), multi.getDataType());

            multi.getConstraints().forEach(con -> {
                col.addConstraint(ConstraintFactory.createCopy(con));
            });

            result.addColumnSpec(new SchemaColumnSpec(col, junctionTableName));

            result.addKeySpec(KeySpecFactory.createForMultiAttribute(ownerSchemaName, junctionTableName));
        }
        else if (attr instanceof CompositeAttribute compAttr) {
            compAttr.getChildAttributes().forEach(child -> {
                fill(new AttributeConversionInput(ownerSchemaName, child, userId), policy, result);
            });
        }
        else if (attr instanceof SingleAttribute singleAttr) {
            SchemaColumn col = new SchemaColumn(singleAttr.getName(), singleAttr.getDataType());

            singleAttr.getConstraints().forEach(con -> {
                col.addConstraint(ConstraintFactory.createCopy(con));
            });

            result.addColumnSpec(new SchemaColumnSpec(col, ownerSchemaName));
        }
    }

}
