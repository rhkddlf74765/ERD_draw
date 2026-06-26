package com.example.ERD_generator.user.workSpace.workSpaceLine.exception;

public class RebalncingRequiredException extends RuntimeException {
    public RebalncingRequiredException() {
        super("sort key 간격이 부족하여 rebalancing 필요");
    }
}
