package application.dto.constraintDTO;

import common.type.ConstraintType;

public class ForeignKeyConstraintDTO implements ConstraintDTO{
    private final String refEntity;
    private final String refAttr;

    public ForeignKeyConstraintDTO(String refEntity, String refAttr) {
        this.refEntity = refEntity;
        this.refAttr = refAttr;
    }
    @Override public ConstraintType getType() { return ConstraintType.FOREIGN_KEY; }
    public String getRefEntity() { return refEntity; }
    public String getRefAttr() { return refAttr; }
}
