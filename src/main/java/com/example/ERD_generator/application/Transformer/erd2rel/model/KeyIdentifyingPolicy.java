package com.example.ERD_generator.application.Transformer.erd2rel.model;

/**
 * FK, PK의 관계 설정 방식을 나타낸다.
 */
public enum KeyIdentifyingPolicy {

    /**
     * FK이면서 동시에 PK
     */
    IDENTIFY,

    /**
     *  PK와 FK가 별도로 존재
     *  PK와 FK가 복합키를 이룸
     */
    NON_IDENTIFY_COMPOSITE,

    /**
     * PK와 FK가 별도로 존재
     * PK와 FK가 독립적으로 존재
     */
    NON_IDENTIFY_INDEPENDENT
}
