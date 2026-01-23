package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.tableLevel;

import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class FKConstraintExportDTO implements ConstraintExportDTO {

    private UUID refEntityId;
    private UUID refAttrId;

    public FKConstraintExportDTO(UUID refEntityId, UUID refAttrId) {
        this.refEntityId = refEntityId;
        this.refAttrId = refAttrId;
    }

    @Override
    public List<String> getValue(){
        return List.of(refEntityId.toString(), refAttrId.toString());
    }
    @Override
    public ConstraintType getType() {
        return ConstraintType.FOREIGN_KEY;
    }

    public UUID getRefEntityId() {
        return refEntityId;
    }

    public UUID getRefAttrId() {
        return refAttrId;
    }
}
