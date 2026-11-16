package com.example.ERD_generator.diagram.application.port.in;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.NodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;

public interface ErDiagramUseCase {

    // 다이어그램 조회용 View를 생성하여 반환할 수 있다.
    DiagramView getDiagram(
            Long workspaceId
    );

    // 스키마 도메인 객체에 대한 변경에 반응하여 다이어그램 요소가 변경될 수 있다.
    DiagramStructureChanged applySchemaMutation(
            Long workspaceId,
            SchemaMutationResult mutation
    );

    // 다이어그램의 특정 노드의 위치를 변경시킬 수 있다.
    NodeMoved moveNode(
            Long workspaceId,
            NodePositionChange change
    );

    // 특정 노드의 스타일을 변경할 수 있다.
    NodeStyleChanged changeNodeStyle(
            Long workspaceId,
            ErdNodeStyleChange change
    );

    // 다이어그램의 모든 노드의 위치를 재계산 할 수 있다.
    DiagramLayoutRearranged rearrangeLayout(
            Long workspaceId
    );

    // 외부 API에서 View를 통해 다이어그램을 DB에 저장할 수 있다.
    DiagramView saveDiagram(
            Long workspaceId,
            DiagramView request
    );

    DiagramViewportView updateViewport(
            Long workspaceId,
            DiagramViewportView request
    );

}
