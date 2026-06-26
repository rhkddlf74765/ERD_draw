package com.example.ERD_generator.diagram.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "relational_diagrams")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DiscriminatorValue("RELATIONAL_DIAGRAM")
public class RelationalDiagram extends WorkSpaceDiagram {

    private RelationalDiagram(Long workspaceId) {
        super(workspaceId);
    }

    public static RelationalDiagram create(Long workspaceId) {
        return new RelationalDiagram(workspaceId);
    }

    public boolean isInitialized() {
        return getWorkspaceId() != null;
    }
}
