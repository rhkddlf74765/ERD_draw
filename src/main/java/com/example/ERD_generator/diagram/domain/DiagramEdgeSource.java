package com.example.ERD_generator.diagram.domain;

/**
 * DiagramEdge 생성을 위한 입력 source 값 객체이다.
 * <p>
 * diagram 도메인이 ERD나 관계형 모델을 직접 알지 않고도 edge를 만들 수 있도록,
 * 상위 변환 계층이 계산한 연결 정보를 전달하기 위해 존재한다.
 */
public record DiagramEdgeSource(
        String fromNodeId,
        String toNodeId,
        String fromField,
        String toField,
        String label,
        String type
) {
}
