package com.example.ERD_generator.user.workSpace.workSpaceLine.exception;

/**
 * 인접 sort key 사이에 새 라인을 삽입할 공간이 없어 재배치가 필요할 때 발생한다.
 */
public class RebalncingRequiredException extends RuntimeException {

    /**
     * 기본 재배치 필요 예외를 생성한다.
     */
    public RebalncingRequiredException() {
        super("Sort key gap is too small; rebalancing is needed.");
    }
}
