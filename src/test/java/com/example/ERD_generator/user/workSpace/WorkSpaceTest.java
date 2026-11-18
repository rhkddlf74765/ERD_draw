package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import java.util.List;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("워크스페이스")
class WorkSpaceTest {

    @Test
    @DisplayName("create validates name and defaults SQL dialect to MYSQL")
    void create_validatesNameAndDefaultsSqlDialect() {
        WorkSpace workSpace = WorkSpace.create(request(" Workspace A ", null));

        assertThat(workSpace.getName()).isEqualTo("Workspace A");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialect.MYSQL);
    }

    @Test
    @DisplayName("create uses requested SQL dialect")
    void create_usesRequestedSqlDialect() {
        WorkSpace workSpace = WorkSpace.create(request("Workspace A", SqlDialect.POSTGRESQL));

        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialect.POSTGRESQL);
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

        workSpace.update(request(" Workspace B ", SqlDialect.POSTGRESQL));

        assertThat(workSpace.getName()).isEqualTo("Workspace B");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialect.POSTGRESQL);
    }

    @Test
    @DisplayName("update ignores blank name and null SQL dialect")
    void update_ignoresBlankNameAndNullDialect() {
        WorkSpace workSpace = WorkSpace.create(request("Workspace A", SqlDialect.POSTGRESQL));

        workSpace.update(request(" ", null));

        assertThat(workSpace.getName()).isEqualTo("Workspace A");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialect.POSTGRESQL);
    }

    private WorkSpaceUpsertRequest request(String name, SqlDialect sqlDialect) {
        return new WorkSpaceUpsertRequest(name, sqlDialect, List.of());
    }
}
