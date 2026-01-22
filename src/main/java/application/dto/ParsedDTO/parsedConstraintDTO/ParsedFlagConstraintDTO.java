package application.dto.ParsedDTO.parsedConstraintDTO;

import common.type.ConstraintType;

import java.util.List;

public class ParsedFlagConstraintDTO implements ParsedConstraintDTO {
    private final ConstraintType type;
    public ParsedFlagConstraintDTO(ConstraintType type) { this.type = type; }
    @Override public ConstraintType getType() { return type; }
    @Override public List<String> getValues() { return null; }
    @Override public String toString() { return "[FlagConstraintDTO] type=" + type; }
}
