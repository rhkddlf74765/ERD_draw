package com.example.ERD_generator.ERDEngine.Domain.attribute;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("CompositeAttribute")
@Getter @Setter
public class CompositeAttribute extends Attribute {

    public CompositeAttribute() {}
    public CompositeAttribute(String name, Long workspaceId) {
        super(name, workspaceId, AttributeKind.COMPOSITE);
    }

}
