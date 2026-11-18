package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("관계형 모델 스냅샷")
class RelationalModelSnapshotTest {

    @Test
    @DisplayName("여러 Table Snapshot을 가진 RelationalModelSnapshot을 생성할 수 있다")
    void createSnapshotWithMultipleTables() {
        // given
        TableSnapshot users =
                table("users");

        TableSnapshot workspace =
                table("workspace");

        // when
        RelationalModelSnapshot snapshot =
                new RelationalModelSnapshot(
                        List.of(
                                users,
                                workspace
                        )
                );

        // then
        assertEquals(
                2,
                snapshot.tables().size()
        );

        assertSame(
                users,
                snapshot.tables().get(0)
        );

        assertSame(
                workspace,
                snapshot.tables().get(1)
        );
    }

    @Test
    @DisplayName("Table Snapshot 순서를 유지한다")
    void preserveTableOrder() {
        // given
        TableSnapshot relation =
                table("relation");

        TableSnapshot users =
                table("users");

        TableSnapshot workspace =
                table("workspace");

        // when
        RelationalModelSnapshot snapshot =
                new RelationalModelSnapshot(
                        List.of(
                                relation,
                                users,
                                workspace
                        )
                );

        // then
        assertEquals(
                List.of(
                        "relation",
                        "users",
                        "workspace"
                ),
                snapshot.tables()
                        .stream()
                        .map(
                                TableSnapshot::name
                        )
                        .toList()
        );
    }

    @Test
    @DisplayName("Table Snapshot 목록은 외부에서 변경할 수 없다")
    void tablesShouldBeImmutableFromOutside() {
        // given
        TableSnapshot users =
                table("users");

        List<TableSnapshot> source =
                new ArrayList<>();

        source.add(
                users
        );

        RelationalModelSnapshot snapshot =
                new RelationalModelSnapshot(
                        source
                );

        // when
        source.add(
                table("workspace")
        );

        // then
        assertEquals(
                1,
                snapshot.tables().size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.tables()
                        .add(
                                table("relation")
                        )
        );
    }

    private TableSnapshot table(
            String name
    ) {
        return new TableSnapshot(
                name,
                List.of(),
                List.of()
        );
    }
}