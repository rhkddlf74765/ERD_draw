package com.example.ERD_generator.relationalModel.state;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "schema_model_state")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SchemaModelState {

    @Id
    @Column(name = "workspace_id")
    private Long workspaceId;

    @Column(name = "schema_version", nullable = false)
    private long schemaVersion;

    public SchemaModelState(Long workspaceId) {
        this.workspaceId = workspaceId;
        this.schemaVersion = 0L;
    }

    public void markChanged() {
        schemaVersion++;
    }
}
