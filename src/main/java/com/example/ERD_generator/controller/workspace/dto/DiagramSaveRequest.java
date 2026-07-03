package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import java.util.List;

/**
 * 클라이언트가 저장하려는 다이어그램 화면 상태를 담는 요청 DTO이다.
 *
 * @param diagramType 저장 대상 다이어그램 종류
 * @param nodes 저장할 노드 목록
 * @param edges 저장할 엣지 목록
 */
public record DiagramSaveRequest(
        DiagramType diagramType,
        List<DiagramNode> nodes,
        List<DiagramEdge> edges
) {
}
