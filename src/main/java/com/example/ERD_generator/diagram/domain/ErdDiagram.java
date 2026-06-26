package com.example.ERD_generator.diagram.domain;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "erd_diagrams")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("ERD")
public class ErdDiagram extends WorkSpaceDiagram {

    private ErdDiagram(Long workspaceId) {
        super(workspaceId);
    }

    public static ErdDiagram create(Long workspaceId) {
        return new ErdDiagram(workspaceId);
    }

}
