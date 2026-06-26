package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineBinding;

public class DefaultLineMappingService implements LineMappingService {

    @Override
    public LineBinding createBinding(LineMappingCommand command) {
        throw unsupported();
    }

    @Override
    public LineBinding updateBinding(LineMappingCommand command) {
        throw unsupported();
    }

    @Override
    public void deleteBinding(Long schemaElementId) {
        if (schemaElementId == null) {
            throw new IllegalArgumentException("schemaElementId is required for delete");
        }
    }

    private UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("Line mapping now binds SchemaElement through WorkSpaceLineEditor.");
    }
}
