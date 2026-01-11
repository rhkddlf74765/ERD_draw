package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;
import application.dto.constraintDTO.ConstraintDTO;
import common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;

public class AttributeDTO implements CommandDTO {

    private final String id;
    private final Action action;
    private final String entityName;
    private final String name;
    private final AttributeType attributeType;
    private final List<ConstraintDTO> constraints;

    public AttributeDTO(Builder builder) {
        this.id = builder.id;
        this.action = builder.action;
        this.entityName = builder.entityName;
        this.name = builder.name;
        this.attributeType = builder.type;
        this.constraints = builder.constraints;
    }
    public static class Builder extends CommandDTOBuilder<Builder> {
        private String entityName;
        private String name;
        private AttributeType type;
        private List<ConstraintDTO> constraints = new ArrayList<>();

        public Builder entityName(String entityName) {this.entityName = entityName;return this;}
        public Builder name(String name) { this.name = name; return this; }
        public Builder type(AttributeType type) { this.type = type; return this; }
        public Builder addConstraint(ConstraintDTO c) {
            this.constraints.add(c);
            return this;
        }

        @Override protected Builder self() { return this; }
        @Override public AttributeDTO build() { return new AttributeDTO(this); }
    }
    public String getEntityName() {
        return entityName;
    }

    public String getName() {
        return name;
    }

    public AttributeType getAttributeType() {
        return attributeType;
    }

    public List<ConstraintDTO> getConstraints() {
        return constraints;
    }

    public AttributeType getType(){
        return attributeType;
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
    public String getId() {
        return id;
    }
}
