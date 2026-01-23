package com.example.ERD_generator.common.type;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum AttributeType {
    INT, VARCHAR, BIGINT, FLOAT, DOUBLE, DATE, TIME, DATETIME, TIMEZONE, TIMESTAMP, BOOLEAN;

    private static final Map<String, AttributeType> map =
            Arrays.stream(values()).collect(Collectors.toMap(Enum::name, e -> e));


    public static AttributeType fromString(String s) {
        AttributeType result = map.get(s.toUpperCase());
        if (result == null) {
            throw new IllegalArgumentException("Unknown attribute type: " + s);
        }
        return result;
    }
}
