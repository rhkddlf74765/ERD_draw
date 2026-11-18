package com.example.ERD_generator.sql.domain.naming;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("제약 조건 이름 생성")
class ConstraintNameGeneratorTest {

    private final ConstraintNameGenerator generator =
            new ConstraintNameGenerator();

    /*
     * =========================================================
     * 기존 Constraint Naming 명세
     * =========================================================
     */

    @Test
    @DisplayName("Primary Key constraint 이름을 생성한다")
    void generatePrimaryKeyName() {
        // when
        String result =
                generator.primaryKey(
                        "users",
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                result.startsWith(
                        "pk_users_"
                )
        );

        assertEquals(
                ConstraintNameGenerator.HASH_LENGTH,
                extractHash(result).length()
        );
    }

    @Test
    @DisplayName("UNIQUE constraint 이름을 생성한다")
    void generateUniqueName() {
        // when
        String result =
                generator.unique(
                        "users",
                        List.of("email"),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                result.startsWith(
                        "uq_users_email_"
                )
        );

        assertEquals(
                ConstraintNameGenerator.HASH_LENGTH,
                extractHash(result).length()
        );
    }

    @Test
    @DisplayName("Composite UNIQUE constraint 이름을 생성한다")
    void generateCompositeUniqueName() {
        // when
        String result =
                generator.unique(
                        "membership",
                        List.of(
                                "workspace_id",
                                "user_id"
                        ),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                result.startsWith(
                        "uq_membership_workspace_id_user_id_"
                )
        );
    }

    @Test
    @DisplayName("Foreign Key constraint 이름을 생성한다")
    void generateForeignKeyName() {
        // when
        String result =
                generator.foreignKey(
                        "orders",
                        List.of("user_id"),
                        "users",
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                result.startsWith(
                        "fk_orders_user_id_users_"
                )
        );
    }

    @Test
    @DisplayName("Composite Foreign Key constraint 이름을 생성한다")
    void generateCompositeForeignKeyName() {
        // given
        String readableName =
                "fk_relation_workspace_id_entity_id_entity";

        String identityKey =
                generator.buildConstraintIdentityKey(
                        "FK",
                        List.of(
                                "relation",
                                "workspace_id",
                                "entity_id",
                                "entity"
                        )
                );

        String expected =
                generator.generate(
                        readableName,
                        identityKey,
                        SqlDialect.POSTGRESQL
                );

        // when
        String result =
                generator.foreignKey(
                        "relation",
                        List.of(
                                "workspace_id",
                                "entity_id"
                        ),
                        "entity",
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                expected,
                result
        );
    }

    @Test
    @DisplayName("CHECK constraint 이름을 생성한다")
    void generateCheckName() {
        // when
        String result =
                generator.check(
                        "users",
                        1,
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                result.startsWith(
                        "ck_users_1_"
                )
        );
    }

    @Test
    @DisplayName("동일한 입력에는 항상 동일한 constraint 이름을 생성한다")
    void generateDeterministicName() {
        // when
        String first =
                generator.foreignKey(
                        "orders",
                        List.of("user_id"),
                        "users",
                        SqlDialect.POSTGRESQL
                );

        String second =
                generator.foreignKey(
                        "orders",
                        List.of("user_id"),
                        "users",
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                first,
                second
        );
    }

    @Test
    @DisplayName("서로 다른 constraint는 충돌하지 않는 이름을 생성해야 한다")
    void generatedNamesShouldNotConflict() {
        // given
        String primaryKey =
                generator.primaryKey(
                        "users",
                        SqlDialect.POSTGRESQL
                );

        String unique =
                generator.unique(
                        "users",
                        List.of("email"),
                        SqlDialect.POSTGRESQL
                );

        String foreignKey =
                generator.foreignKey(
                        "users",
                        List.of("workspace_id"),
                        "workspace",
                        SqlDialect.POSTGRESQL
                );

        String check =
                generator.check(
                        "users",
                        1,
                        SqlDialect.POSTGRESQL
                );

        // when
        Set<String> generatedNames =
                new HashSet<>(
                        List.of(
                                primaryKey,
                                unique,
                                foreignKey,
                                check
                        )
                );

        // then
        assertEquals(
                4,
                generatedNames.size()
        );
    }

    @Test
    @DisplayName("허용되는 identifier 길이를 초과하는 constraint 이름을 처리한다")
    void handleConstraintNameLengthLimit() {
        // given
        String tableName =
                "very_long_workspace_entity_relationship_mapping_table_name";

        List<String> columns =
                List.of(
                        "very_long_workspace_identifier_column",
                        "very_long_entity_identifier_column"
                );

        // when
        String result =
                generator.unique(
                        tableName,
                        columns,
                        SqlDialect.POSTGRESQL
                );

        // then
        int actualLength =
                result.getBytes(
                        StandardCharsets.UTF_8
                ).length;

        int maximumLength =
                SqlDialect.POSTGRESQL
                        .properties()
                        .maxIdentifierLength();

        assertTrue(
                actualLength
                        <= maximumLength
        );
    }

    /*
     * =========================================================
     * Constraint Identity 명세
     * =========================================================
     */

    @Test
    @DisplayName("동일한 constraint 정보는 항상 동일한 identity key를 생성한다")
    void generateDeterministicConstraintIdentityKey() {
        // given
        List<String> components =
                List.of(
                        "user_profile",
                        "email"
                );

        // when
        String first =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        components
                );

        String second =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        components
                );

        // then
        assertEquals(
                first,
                second
        );

        assertEquals(
                "6:UNIQUE|12:user_profile|5:email|",
                first
        );
    }

    @Test
    @DisplayName("읽기용 이름이 충돌하더라도 서로 다른 constraint는 서로 다른 identity key를 생성한다")
    void distinguishConstraintIdentityKeyOnReadableNameCollision() {
        // given
        /*
         * 단순 "_" 연결이라면 둘 다
         *
         * uq_user_profile_email
         *
         * 이 된다.
         */

        // when
        String first =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "user_profile",
                                "email"
                        )
                );

        String second =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "user",
                                "profile_email"
                        )
                );

        // then
        assertNotEquals(
                first,
                second
        );
    }

    /*
     * =========================================================
     * Hash 명세
     * =========================================================
     */

    @Test
    @DisplayName("동일한 identity key는 항상 동일한 short hash를 생성한다")
    void generateDeterministicShortHash() {
        // given
        String identityKey =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "user_profile",
                                "email"
                        )
                );

        // when
        String first =
                generator.shortHash(
                        identityKey
                );

        String second =
                generator.shortHash(
                        identityKey
                );

        // then
        assertEquals(
                first,
                second
        );

        assertEquals(
                ConstraintNameGenerator.HASH_LENGTH,
                first.length()
        );

        /*
         * SHA-256 + 앞 24 hex라는 현재 naming 정책까지 고정한다.
         */
        assertEquals(
                "0c3d83b7ea4a8aaefbabd901",
                first
        );
    }

    @Test
    @DisplayName("서로 다른 identity key는 충돌 상황에서 서로 다른 short hash를 생성한다")
    void distinguishShortHashForDifferentConstraintIdentity() {
        // given
        String firstIdentity =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "user_profile",
                                "email"
                        )
                );

        String secondIdentity =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "user",
                                "profile_email"
                        )
                );

        // when
        String firstHash =
                generator.shortHash(
                        firstIdentity
                );

        String secondHash =
                generator.shortHash(
                        secondIdentity
                );

        // then
        assertNotEquals(
                firstHash,
                secondHash
        );
    }

    /*
     * =========================================================
     * Final Generation 명세
     * =========================================================
     */

    @Test
    @DisplayName("동일한 readable name과 identity key는 항상 동일한 최종 이름을 생성한다")
    void generateDeterministicFinalName() {
        // given
        String readableName =
                "uq_users_email";

        String identityKey =
                generator.buildConstraintIdentityKey(
                        "UNIQUE",
                        List.of(
                                "users",
                                "email"
                        )
                );

        // when
        String first =
                generator.generate(
                        readableName,
                        identityKey,
                        SqlDialect.POSTGRESQL
                );

        String second =
                generator.generate(
                        readableName,
                        identityKey,
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                first,
                second
        );

        assertEquals(
                readableName
                        + "_"
                        + generator.shortHash(
                        identityKey
                ),
                first
        );
    }

    /*
     * =========================================================
     * Collision Prevention 명세
     * =========================================================
     */

    @Test
    @DisplayName("단순 문자열 결합이라면 충돌하는 constraint도 hash를 통해 구분한다")
    void resolveReadableNameCollisionWithHash() {
        // when
        String first =
                generator.unique(
                        "user_profile",
                        List.of("email"),
                        SqlDialect.POSTGRESQL
                );

        String second =
                generator.unique(
                        "user",
                        List.of("profile_email"),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertTrue(
                first.startsWith(
                        "uq_user_profile_email_"
                )
        );

        assertTrue(
                second.startsWith(
                        "uq_user_profile_email_"
                )
        );

        assertNotEquals(
                first,
                second
        );

        assertNotEquals(
                extractHash(first),
                extractHash(second)
        );
    }

    @Test
    @DisplayName("길이 제한으로 동일하게 잘릴 constraint 이름도 hash를 통해 구분한다")
    void resolveTruncatedNameCollisionWithHash() {
        // given
        String tableName =
                "very_long_workspace_relationship_mapping_table";

        String commonColumnPrefix =
                "extremely_long_relationship_participant_identifier_";

        String firstColumn =
                commonColumnPrefix
                        + "first";

        String secondColumn =
                commonColumnPrefix
                        + "second";

        // when
        String first =
                generator.unique(
                        tableName,
                        List.of(firstColumn),
                        SqlDialect.POSTGRESQL
                );

        String second =
                generator.unique(
                        tableName,
                        List.of(secondColumn),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                readablePart(first),
                readablePart(second)
        );

        assertNotEquals(
                extractHash(first),
                extractHash(second)
        );

        assertNotEquals(
                first,
                second
        );

        int maxLength =
                SqlDialect.POSTGRESQL
                        .properties()
                        .maxIdentifierLength();

        assertTrue(
                first.getBytes(
                        StandardCharsets.UTF_8
                ).length <= maxLength
        );

        assertTrue(
                second.getBytes(
                        StandardCharsets.UTF_8
                ).length <= maxLength
        );
    }

    @Test
    @DisplayName("길이가 긴 동일 constraint도 반복 생성 시 항상 같은 이름을 생성한다")
    void generateDeterministicLongConstraintName() {
        // given
        String tableName =
                "very_long_workspace_relationship_mapping_table";

        List<String> columns =
                List.of(
                        "extremely_long_workspace_identifier_column",
                        "extremely_long_relationship_identifier_column",
                        "extremely_long_participant_identifier_column"
                );

        // when
        String first =
                generator.unique(
                        tableName,
                        columns,
                        SqlDialect.POSTGRESQL
                );

        String second =
                generator.unique(
                        tableName,
                        columns,
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                first,
                second
        );

        assertEquals(
                extractHash(first),
                extractHash(second)
        );

        assertTrue(
                first.getBytes(
                        StandardCharsets.UTF_8
                ).length
                        <= SqlDialect.POSTGRESQL
                        .properties()
                        .maxIdentifierLength()
        );
    }

    /*
     * =========================================================
     * Dialect Length Policy 명세
     * =========================================================
     */

    @Test
    @DisplayName("PostgreSQL identifier는 byte 단위 길이 제한을 따른다")
    void postgreSqlIdentifierLengthUsesByteUnit() {
        // given
        String tableName =
                "사용자관계테이블사용자관계테이블"
                        + "사용자관계테이블사용자관계테이블";

        // when
        String result =
                generator.primaryKey(
                        tableName,
                        SqlDialect.POSTGRESQL
                );

        // then
        int actualBytes =
                result.getBytes(
                        StandardCharsets.UTF_8
                ).length;

        assertTrue(
                actualBytes
                        <= SqlDialect.POSTGRESQL
                        .properties()
                        .maxIdentifierLength()
        );
    }

    /*
     * =========================================================
     * Test Helpers
     * =========================================================
     */

    private String extractHash(
            String generatedName
    ) {
        return generatedName.substring(
                generatedName.length()
                        - ConstraintNameGenerator.HASH_LENGTH
        );
    }

    private String readablePart(
            String generatedName
    ) {
        return generatedName.substring(
                0,
                generatedName.length()
                        - ConstraintNameGenerator.HASH_LENGTH
                        - 1
        );
    }
}