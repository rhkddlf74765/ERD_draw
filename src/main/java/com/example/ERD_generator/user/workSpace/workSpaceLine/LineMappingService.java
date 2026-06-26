package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineBinding;

public interface LineMappingService {
    LineBinding createBinding(LineMappingCommand command);
    LineBinding updateBinding(LineMappingCommand command);
    void deleteBinding(Long schemaElementId);
}
