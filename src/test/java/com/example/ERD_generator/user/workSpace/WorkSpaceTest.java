package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.exception.BusinessException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import java.util.List;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("워크스페이스")
class WorkSpaceTest {

    @Test
    @DisplayName("이름 앞뒤 공백을 지우고, 방언을 지정하지 않으면 구현된 PostgreSQL을 쓴다")
    void create_validatesNameAndDefaultsSqlDialect() {
        WorkSpace workSpace = WorkSpace.create(request(" Workspace A ", null));

        assertThat(workSpace.getName()).isEqualTo("Workspace A");
        assertThat(workSpace.getSqlDialect()).isEqualTo(SqlDialect.POSTGRESQL);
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


    @Nested
    @DisplayName("실습 작업 공간")
    class Practice {

        @Test
        @DisplayName("실습 작업 공간으로 만들면 실습 표시가 켜진다")
        void createPracticeMarksPractice() {
            // when
            WorkSpace workSpace = WorkSpace.createPractice("Tutorial - Practice");

            // then
            assertThat(workSpace.isPractice()).isTrue();
        }

        @Test
        @DisplayName("일반 작업 공간은 실습 표시가 꺼져 있다")
        void createDoesNotMarkPractice() {
            // when
            WorkSpace workSpace = WorkSpace.create(request("Workspace A", null));

            // then
            assertThat(workSpace.isPractice()).isFalse();
        }

        @Test
        @DisplayName("실습 작업 공간을 남기면 새 이름으로 바뀌고 실습 표시가 꺼진다")
        void keepRenamesAndClearsPractice() {
            // given
            WorkSpace workSpace = WorkSpace.createPractice("Tutorial - Practice");

            // when
            workSpace.keepAsWorkspace(" Library ");

            // then
            assertThat(workSpace.getName()).isEqualTo("Library");
            assertThat(workSpace.isPractice()).isFalse();
        }

        @Test
        @DisplayName("남길 때 이름이 비어 있으면 예외가 발생하고 실습 표시는 그대로다")
        void keepRejectsBlankName() {
            // given
            WorkSpace workSpace = WorkSpace.createPractice("Tutorial - Practice");

            // when & then
            assertThatThrownBy(() -> workSpace.keepAsWorkspace(" "))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(workSpace.isPractice()).isTrue();
        }

        @Test
        @DisplayName("실습 작업 공간이 아니면 남기기를 할 수 없다")
        void keepRejectsNonPractice() {
            // given
            WorkSpace workSpace = WorkSpace.create(request("Workspace A", null));

            // when & then
            assertThatThrownBy(() -> workSpace.keepAsWorkspace("Library"))
                    .isInstanceOf(BusinessException.class);
        }
    }

    private WorkSpaceUpsertRequest request(String name, SqlDialect sqlDialect) {
        return new WorkSpaceUpsertRequest(name, sqlDialect, List.of());
    }
}
