package com.example.ERD_generator.common.type;

public enum Participation{
    TOTAL, PARTIAL;

    public static Participation fromString(String participation){
        Participation result;
        switch(participation.toUpperCase()){
            case "TOTAL" -> result = TOTAL;
            case "PARTIAL" -> result = PARTIAL;
            default -> throw new IllegalArgumentException("Invalid participation: " + participation);
        }
        return result;
    }
}