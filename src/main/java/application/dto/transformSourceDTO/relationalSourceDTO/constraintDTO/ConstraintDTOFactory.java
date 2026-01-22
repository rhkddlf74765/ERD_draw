package application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO;

import ERDEngine.Domain.Constraints.Constraint;
import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.columnLevel.DefaultConstraintDTO;
import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.columnLevel.SimpleConstraintDTO;
import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.tableLevel.FKConstraintDTO;
import common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class ConstraintDTOFactory {
    public static ConstraintDTO createConstraintDTO(Constraint con) {
        List<String> values = con.getValue();
        return switch (con.getType()){
            case PRIMARY_KEY -> new SimpleConstraintDTO(ConstraintType.PRIMARY_KEY);
            case FOREIGN_KEY -> new FKConstraintDTO(UUID.fromString(values.get(0)), UUID.fromString(values.get(1)));
            case UNIQUE_KEY -> new SimpleConstraintDTO(ConstraintType.UNIQUE_KEY);
            case NOT_NULL -> new SimpleConstraintDTO(ConstraintType.NOT_NULL);
            case DEFAULT -> new DefaultConstraintDTO(values.getFirst());
        };
    }
}
