package com.example.ERD_generator.diagram;

import com.example.ERD_generator.user.WorkSpace;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "relational_diagrams")
public class RelationalDiagram extends WorkspaceDiagram {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false, unique = true)
    private WorkSpace workspace;
}
