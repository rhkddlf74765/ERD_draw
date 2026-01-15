package application.dto.constraintDTO;

import common.type.ConstraintType;

import java.util.List;

public interface ConstraintDTO {
    ConstraintType getType();
    List<String> getValues();
}
