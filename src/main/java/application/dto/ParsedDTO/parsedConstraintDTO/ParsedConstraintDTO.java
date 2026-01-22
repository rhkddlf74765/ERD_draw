package application.dto.ParsedDTO.parsedConstraintDTO;

import common.type.ConstraintType;

import java.util.List;

public interface ParsedConstraintDTO {
    ConstraintType getType();
    List<String> getValues();
}
