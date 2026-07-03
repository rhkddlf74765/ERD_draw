package com.example.ERD_generator.user.workSpace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkSpaceTest {

    @Test
    @DisplayName("create validates name and defaults SQL dialect to MYSQL")
    void create_validatesNameAndDefaultsSqlDialect() {
        WorkSpace workSpace = WorkSpace.create(request(" Workspace A ", null));

        assertThat(workSpace.getName()).isEqualTo("Workspace A");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialectType.MYSQL);
    }

    @Test
    @DisplayName("create uses requested SQL dialect")
    void create_usesRequestedSqlDialect() {
        WorkSpace workSpace = WorkSpace.create(request("Workspace A", SqlDialectType.POSTGRESQL));

        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialectType.POSTGRESQL);
    }

    @Test
    @DisplayName("create rejects blank name")
    void create_rejectsBlankName() {
        assertThatThrownBy(() -> WorkSpace.create(request(" ", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("update changes non-blank name and non-null SQL dialect")
    void update_changesProvidedFields() {
        WorkSpace workSpace = WorkSpace.create(request("Workspace A", null));

        workSpace.update(request(" Workspace B ", SqlDialectType.POSTGRESQL));

        assertThat(workSpace.getName()).isEqualTo("Workspace B");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialectType.POSTGRESQL);
    }

    @Test
    @DisplayName("update ignores blank name and null SQL dialect")
    void update_ignoresBlankNameAndNullDialect() {
        WorkSpace workSpace = WorkSpace.create(request("Workspace A", SqlDialectType.POSTGRESQL));

        workSpace.update(request(" ", null));

        assertThat(workSpace.getName()).isEqualTo("Workspace A");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialectType.POSTGRESQL);
    }

    private WorkSpaceUpsertRequest request(String name, SqlDialectType sqlDialect) {
        return new WorkSpaceUpsertRequest(name, sqlDialect, List.of());
    }
}
