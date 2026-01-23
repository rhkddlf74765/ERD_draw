package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;

public class ParsedAttributeDTO implements ParsedDTO {

    private final int lineNum;
    private final Action action;
    private final int entityLineNum;
    private final String name;
    private final AttributeType attributeType;
    private final List<ParsedConstraintDTO> constraints;

    public ParsedAttributeDTO(Builder builder) {
        this.lineNum = builder.lineNum;
        this.action = builder.action;
        this.entityLineNum = builder.entityLineNum;
        this.name = builder.name;
        this.attributeType = builder.type;
        this.constraints = builder.constraints;
    }
    public static class Builder extends ParsedDTOBuilder<Builder> {
        private int entityLineNum;
        private String name;
        private AttributeType type;
        private List<ParsedConstraintDTO> constraints = new ArrayList<>();

        public Builder entityLineNum(int entityLineNum) {this.entityLineNum = entityLineNum ;return this;}
        public Builder name(String name) { this.name = name; return this; }
        public Builder type(AttributeType type) { this.type = type; return this; }
        public Builder addConstraint(ParsedConstraintDTO c) {
            this.constraints.add(c);
            return this;
        }

        @Override protected Builder self() { return this; }
        @Override public ParsedAttributeDTO build() { return new ParsedAttributeDTO(this); }
    }
    public int getEntityLineNum() {
        return entityLineNum;
    }

    public String getName() {
        return name;
    }

    public AttributeType getAttributeType() {
        return attributeType;
    }

    public List<ParsedConstraintDTO> getConstraints() {
        return constraints;
    }

    public AttributeType getType(){
        return attributeType;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[AttributeDTO] \nEntityLineNum = ").append(entityLineNum).append("\nline = ").append(lineNum).append("\nattrName = ").append(name).append("\ntype = ").append(attributeType).append("\nconstraints = ").append(constraints).append("\n");
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ATTRIBUTE;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
