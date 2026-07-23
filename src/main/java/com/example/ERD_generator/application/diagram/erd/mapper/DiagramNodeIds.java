package com.example.ERD_generator.application.diagram.erd.mapper;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

/**
 * ERD 기반 다이어그램 노드 id 생성 규칙을 모아둔 유틸리티이다.
 * <p>
 * entity/relationship/attribute prefix 규칙이 여러 mapper와 edge 생성 로직에 흩어지지 않도록 하기 위해 존재한다.
 */
public final class DiagramNodeIds {

    private DiagramNodeIds() {
    }

    /**
     * Entity source에 대응하는 diagram node id를 만든다.
     */
    public static String entity(Long id) {
        return "entity-" + id;
    }

    /**
     * Relationship source에 대응하는 diagram node id를 만든다.
     */
    public static String relationship(Long id) {
        return "relationship-" + id;
    }

    /**
     * Attribute source에 대응하는 diagram node id를 만든다.
     */
    public static String attribute(Long id) {
        return "attribute-" + id;
    }

    /**
     * source 타입과 id를 기준으로 owner node id를 만든다.
     */
    public static String from(EntryType type, Long id) {
        return switch (type) {
            case ENTITY -> entity(id);
            case RELATIONSHIP -> relationship(id);
            case ATTRIBUTE -> attribute(id);
            default -> throw new IllegalArgumentException("Unsupported diagram node type: " + type);
        };
    }
}
