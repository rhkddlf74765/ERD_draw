package relationalModel;

import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.EntityType;
import ERDEngine.Factory.ConstraintFactory;
import common.type.ConstraintType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Table extends RelationalSchema{

    private List<Column> columns = new ArrayList<>();

    public Table(EntityType e) {
        super(e.getId(), e.getName());
        e.getAttributes().forEach(attr -> {
            this.columns.add(new Column(attr));
        });
    }

    public addFk(Column c){
        if (!c.getAttr().hasConstraint(ConstraintType.FOREIGN_KEY)){
            c.getAttr().addConstraint(ConstraintFactory.createConstraint(ConstraintType.FOREIGN_KEY));
        }
    }

}
