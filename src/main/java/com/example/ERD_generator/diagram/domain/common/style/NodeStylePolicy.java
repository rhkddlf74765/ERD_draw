package com.example.ERD_generator.diagram.domain.common.style;

import com.example.ERD_generator.diagram.domain.common.DiagramNodeType;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public interface NodeStylePolicy <
        T extends DiagramNodeType,
        S extends NodeStyle<SH>,
        SH extends NodeShape
        >{

    /**
     * 이 다이어그램에서 스타일 지정 대상으로 지원하는 노드 타입.
     */
    Set<T> supportedTypes();

    /**
     * 해당 타입에 허용되는 shape
     */
    Set<SH> allowedShapesOf(T type);

    /**
     * 다이어그램에 허용되는 타입과 shape 셋을 반환
     */
    default Map<T, Set<SH>> allowedShapes() {
        return supportedTypes().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Function.identity(),
                        this::allowedShapesOf
                ));
    }

    /**
     * 해당 타입의 기본 스타일.
     */
    S defaultStyleOf(T type);

    /**
     * 요청된 스타일이 해당 타입에 적용 가능한지 검증.
     */
    void validate(T type, S style);

    default boolean supports(T type) {
        return supportedTypes().contains(type);
    }

}
