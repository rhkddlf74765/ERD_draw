package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class ParsedForeignKeyConstraintDTO implements ParsedConstraintDTO {
    private final String refEntity;
    private final String refAttr;

    public ParsedForeignKeyConstraintDTO(String refEntity, String refAttr) {
        this.refEntity = refEntity;
        this.refAttr = refAttr;
    }
    @Override public ConstraintType getType() { return ConstraintType.FOREIGN_KEY; }
    @Override public List<String> getValues() {
        return List.of(refEntity, refAttr);
    }

    @Override public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[ForeignKeyContraintDTO] refer : ").append(refEntity).append(", refer attr : ").append(refAttr);
        return sb.toString();
    }
}
