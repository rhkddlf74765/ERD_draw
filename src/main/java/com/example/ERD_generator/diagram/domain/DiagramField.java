package com.example.ERD_generator.diagram.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Embeddable
public class DiagramField {

    @Column(name = "field_name")
    private String name;

    @Column(name = "field_type")
    private String type;

    @Column(name = "field_constraints", length = 1000)
    private String constraints;

    public DiagramField(String name, String type, String constraints) {
        this.name = name;
        this.type = type;
        this.constraints = constraints;
    }
}
