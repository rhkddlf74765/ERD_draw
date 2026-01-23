package com.example.ERD_generator.common.type;

public enum Cardinality{
    ONE, MANY;

    public static Cardinality fromString(String cardinality){
        Cardinality result;
        switch(cardinality){
            case "1" -> result = ONE;
            case "N" -> result = MANY;
            default -> throw new IllegalArgumentException("Invalid cardinality: " + cardinality);
        }
        return result;
    }
}
