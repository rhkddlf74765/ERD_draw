package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.result.SchemaDeleteResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SchemaLineDeleteHandler {

    private final LineSchemaCommandFacade lineSchemaCommandFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final WorkSpaceLineQueryService lineQueryService;

    LineCommandResult delete(Long workspaceId, DeleteLineRequest request) {
        WorkSpaceLine line = lineQueryService.findLineById(workspaceId, request.lineId());

        if (line.isEmptySlot()) {
            return deleteEmptyLine(line);
        }

        return deleteBoundLine(workspaceId, line);
    }

    private LineCommandResult deleteEmptyLine(WorkSpaceLine line) {
        lineEditor.deleteLine(line);

        return new LineCommandResult.LineDeleted(
                List.of(line.getLineId())
        );
    }

    private LineCommandResult deleteBoundLine(Long workspaceId, WorkSpaceLine line) {
        SchemaDeleteResult result = lineSchemaCommandFacade.delete(workspaceId, line);

        result.deletedLineIds().forEach(lineId -> lineEditor.deleteLine(workspaceId, lineId));

        return new LineCommandResult.LineDeleted(
                result.deletedLineIds()
        );
    }

}
