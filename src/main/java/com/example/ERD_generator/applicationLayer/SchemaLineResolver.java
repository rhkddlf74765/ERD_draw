package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SchemaLineResolver {

    private final WorkSpaceLineQueryService lineQueryService;

    WorkSpaceLine resolve(Long workspaceId, UpsertLineRequest request) {

        if (request.lineNumber() == null || request.lineNumber() < 0) {
            throw new IllegalArgumentException("line number is invalid");
        }

        if (request.lineId() != null && !request.lineId().isBlank()) {
            return lineQueryService.findLineById(workspaceId, request.lineId());
        }

        return lineQueryService.findLineByDisplayNumber(
                workspaceId,
                request.lineNumber()
        );
    }
}
