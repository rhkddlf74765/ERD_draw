package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.relationalModel.snapshot.constraint.NotNullConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("테이블 스냅샷")
class TableSnapshotTest {

    @Test
    @DisplayName("Column과 TableConstraint를 가진 Table Snapshot을 생성할 수 있다")
    void createTableSnapshot() {
        // given
        ColumnSnapshot id =
                column(
                        "id",
                        RelationalTypeFamily.BIGINT
                );

        ColumnSnapshot email =
                column(
                        "email",
                        RelationalTypeFamily.VARCHAR
                );

        PrimaryKeyConstraintSnapshot primaryKey =
                new PrimaryKeyConstraintSnapshot(
                        List.of("id")
                );

        // when
        TableSnapshot snapshot =
                new TableSnapshot(
                        "users",
                        List.of(
                                id,
                                email
                        ),
                        List.of(
                                primaryKey
                        )
                );

        // then
        assertEquals(
                "users",
                snapshot.name()
        );

        assertEquals(
                2,
                snapshot.columns().size()
        );

        assertEquals(
                List.of(
                        "id",
                        "email"
                ),
                snapshot.columns()
                        .stream()
                        .map(
                                ColumnSnapshot::name
                        )
                        .toList()
        );

        assertEquals(
                1,
                snapshot.constraints().size()
        );

        assertEquals(
                primaryKey,
                snapshot.constraints()
                        .get(0)
        );
    }

    @Test
    @DisplayName("Column 목록은 외부에서 변경할 수 없다")
    void columnsShouldBeImmutableFromOutside() {
        // given
        List<ColumnSnapshot> source =
                new ArrayList<>();

        source.add(
                column(
                        "id",
                        RelationalTypeFamily.BIGINT
                )
        );

        TableSnapshot snapshot =
                new TableSnapshot(
                        "users",
                        source,
                        List.of()
                );

        // when
        source.add(
                column(
                        "email",
                        RelationalTypeFamily.VARCHAR
                )
        );

        // then
        assertEquals(
                1,
                snapshot.columns().size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.columns()
                        .add(
                                column(
                                        "name",
                                        RelationalTypeFamily.VARCHAR
                                )
                        )
        );
    }

    @Test
    @DisplayName("Constraint 목록은 외부에서 변경할 수 없다")
    void constraintsShouldBeImmutableFromOutside() {
        // given
        List<TableConstraintSnapshot> source =
                new ArrayList<>();

        source.add(
                new PrimaryKeyConstraintSnapshot(
                        List.of("id")
                )
        );

        TableSnapshot snapshot =
                new TableSnapshot(
                        "users",
                        List.of(
                                column(
                                        "id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        source
                );

        // when
        source.clear();

        // then
        assertEquals(
                1,
                snapshot.constraints().size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.constraints()
                        .add(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of("id")
                                )
                        )
        );
    }

    /*
     * =========================================================
     * Fixtures
     * =========================================================
     */

    private ColumnSnapshot column(
            String name,
            RelationalTypeFamily family
    ) {
        return new ColumnSnapshot(
                name,
                new ColumnTypeSnapshot(
                        family,
                        null,
                        null,
                        null
                ),
                List.of(
                        new NotNullConstraintSnapshot()
                )
        );
    }
}