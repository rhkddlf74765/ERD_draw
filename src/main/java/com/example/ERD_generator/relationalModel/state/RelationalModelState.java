package com.example.ERD_generator.relationalModel.state;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "relational_model_state")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RelationalModelState {

    @Id
    @Column(name = "workspace_id")
    private Long workspaceId;

    @Column(name = "mapped_schema_version", nullable = false)
    private long mappedSchemaVersion = -1L;

    @Column(name = "relational_model_version", nullable = false)
    private long relationalModelVersion;

    public RelationalModelState(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public boolean isMappedFrom(long schemaVersion) {
        return mappedSchemaVersion == schemaVersion;
    }

    public void markRegeneratedFrom(long schemaVersion) {
        mappedSchemaVersion = schemaVersion;
        relationalModelVersion++;
    }
}
