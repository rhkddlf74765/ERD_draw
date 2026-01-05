package domain.Schema.Domain.Constraints;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum ConstraintType {
    PRIMARY_KEY, FOREIGN_KEY, UNIQUE_KEY, NOT_NULL, DEFAULT;

    private static final Map<String, ConstraintType> map =
            Arrays.stream(values()).collect(Collectors.toMap(Enum::name, e -> e));


    public static ConstraintType fromString(String s) {
        ConstraintType result = map.get(s.toUpperCase());
        if (result == null) {
            throw new IllegalArgumentException("Unknown constraint type: " + s);
        }
        return result;
    }
}
