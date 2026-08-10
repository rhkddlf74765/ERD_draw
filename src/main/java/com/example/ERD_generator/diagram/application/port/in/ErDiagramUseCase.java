package com.example.ERD_generator.diagram.application.port.in;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.NodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;

public interface ErDiagramUseCase {

    DiagramView getDiagram(
            Long workspaceId
    );

    DiagramStructureChanged applySchemaMutation(
            Long workspaceId,
            SchemaMutationResult mutation
    );

    NodeMoved moveNode(
            Long workspaceId,
            NodePositionChange change
    );

    NodeStyleChanged changeNodeStyle(
            Long workspaceId,
            ErdNodeStyleChange change
    );

    DiagramLayoutRearranged rearrangeLayout(
            Long workspaceId
    );

}
