package com.example.ERD_generator.ERDEngine.Domain.Relationship;

public enum RelationMappingType {
    ONE_TO_ONE(false),
    ONE_TO_MANY(false),
    MANY_TO_MANY(true), // 연결 테이블 필요
    N_ARY(true);

    private final boolean needJunctionTable;

    RelationMappingType(boolean needJuctionTable) {
        this.needJunctionTable = needJuctionTable;
    }

    public boolean isNeedsJuctionTable(){
        return needJunctionTable;
    }
}
