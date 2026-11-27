package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdateRequest;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.exception.UnsupportedSqlDialectException;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@DisplayName("워크스페이스 생명주기의 SQL 방언 검증")
class WorkSpaceLifecycleServiceTest {

    private UserRepository userRepository;
    private WorkSpaceRepository workSpaceRepository;
    private WorkSpaceLifecycleService service;

    /**
     * PostgreSQL 생성기만 등록된 서비스를 만든다. 저장소는 호출되지 않아야 하므로 mock으로 둔다.
     */
    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        workSpaceRepository = mock(WorkSpaceRepository.class);
        SqlDialectGeneratorResolver resolver = new SqlDialectGeneratorResolver(List.of(new SqlDialectGenerator() {
            @Override
            public SqlDialect dialect() {
                return SqlDialect.POSTGRESQL;
            }

            @Override
            public List<String> generate(SqlPreparationContext context) {
                return List.of();
            }
        }));
        service = new WorkSpaceLifecycleService(
                userRepository,
                workSpaceRepository,
                mock(WorkSpaceLineEditor.class),
                mock(ErDiagramFactory.class),
                mock(ErDiagramRepository.class),
                resolver
        );
    }

    @Test
    @DisplayName("생성기가 구현되지 않은 방언으로는 작업 공간을 만들 수 없다")
    void createRejectsUnsupportedDialect() {
        // when & then
        assertThatThrownBy(() -> service.createWorkspace(1L, new WorkspaceCreateRequest("ws", SqlDialect.MYSQL)))
                .isInstanceOfSatisfying(UnsupportedSqlDialectException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.UNSUPPORTED_SQL_DIALECT);
                    assertThat(e.getDialect()).isEqualTo(SqlDialect.MYSQL);
                });
        verifyNoInteractions(userRepository, workSpaceRepository);
    }

    @Test
    @DisplayName("생성기가 구현되지 않은 방언으로는 작업 공간 방언을 바꿀 수 없다")
    void updateRejectsUnsupportedDialect() {
        // when & then
        assertThatThrownBy(() -> service.updateWorkspaceMeta(1L, 2L, new WorkspaceUpdateRequest("ws", SqlDialect.MARIADB)))
                .isInstanceOfSatisfying(UnsupportedSqlDialectException.class, e ->
                        assertThat(e.getDialect()).isEqualTo(SqlDialect.MARIADB));
        verifyNoInteractions(workSpaceRepository);
    }
}
