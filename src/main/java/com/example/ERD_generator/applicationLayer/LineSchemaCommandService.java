package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 라인 기반 schema command 유스케이스의 외부 진입점이다.
 */
@Service
@RequiredArgsConstructor
public class LineSchemaCommandService {

    private final SchemaLineUpsertHandler upsertHandler;
    private final SchemaLineDeleteHandler deleteHandler;
    private final SchemaCommandResponseAssembler responseAssembler;

    @Transactional
    public DiagramCommandResponse deleteLine(Long workspaceId, DeleteLineRequest request) {
        return toResponse(workspaceId, deleteHandler.delete(workspaceId, request));
    }

    @Transactional
    @MeasureExecutionTime
    public DiagramCommandResponse upsertLine(Long workspaceId, UpsertLineRequest request) throws ParseException {
        return toResponse(workspaceId, upsertHandler.upsert(workspaceId, request));
    }

    private DiagramCommandResponse toResponse(Long workspaceId, LineCommandResult result) {
        return responseAssembler.toResponse(workspaceId, result);
    }
}
