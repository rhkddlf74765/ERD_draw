package relationalModel;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.Constraints.Constraint;

import java.util.ArrayList;
import java.util.List;

public class Column {
    private Attribute attr;

    public Column(Attribute attr) {
        this.attr = attr;
    }
    public Attribute getAttr(){
        return attr;
    }
}
