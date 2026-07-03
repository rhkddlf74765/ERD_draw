package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import java.util.List;

/**
 * 다이어그램의 노드와 엣지 목록을 클라이언트에 전달하는 응답 DTO이다.
 *
 * @param nodes 다이어그램 노드 목록
 * @param edges 다이어그램 엣지 목록
 */
public record DiagramDataResponse(
        List<DiagramNode> nodes,
        List<DiagramEdge> edges
) {
    /**
     * 도메인 다이어그램 데이터를 응답 DTO로 변환한다.
     * <p>
     * null 다이어그램 데이터는 빈 노드/엣지 목록으로 보정한다.
     *
     * @param diagramData 도메인 다이어그램 데이터
     * @return 다이어그램 데이터 응답
     */
    public static DiagramDataResponse from(DiagramData diagramData) {
        if (diagramData == null) {
            return new DiagramDataResponse(List.of(), List.of());
        }

        return new DiagramDataResponse(
                diagramData.getNodes() == null ? List.of() : List.copyOf(diagramData.getNodes()),
                diagramData.getEdges() == null ? List.of() : List.copyOf(diagramData.getEdges())
        );
    }
}
