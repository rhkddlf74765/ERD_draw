package application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.tableLevel;

import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.ConstraintDTO;
import common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class FKConstraintDTO implements ConstraintDTO {

    private UUID refEntityId;
    private UUID refAttrId;

    public FKConstraintDTO(UUID refEntityId, UUID refAttrId) {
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
