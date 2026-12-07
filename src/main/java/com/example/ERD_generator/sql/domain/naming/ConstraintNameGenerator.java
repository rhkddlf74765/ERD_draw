package com.example.ERD_generator.sql.domain.naming;

import com.example.ERD_generator.sql.domain.dialect.IdentifierLengthUnit;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectProperties;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

public final class ConstraintNameGenerator {

    static final int HASH_LENGTH = 24;

    public String primaryKey(
            String tableName,
            SqlDialect dialect
    ) {
        requireName(tableName, "tableName");
        Objects.requireNonNull(dialect);

        String readableName =
                "pk_" + tableName;

        String constraintIdentityKey =
                buildConstraintIdentityKey(
                        "PK",
                        List.of(tableName)
                );

        return generate(
                readableName,
                constraintIdentityKey,
                dialect
        );
    }

    public String unique(
            String tableName,
            List<String> columns,
            SqlDialect dialect
    ) {
        requireName(tableName, "tableName");
        requireColumns(columns);
        Objects.requireNonNull(dialect);

        String readableName =
                "uq_"
                        + tableName
                        + "_"
                        + String.join("_", columns);

        String constraintIdentityKey =
                buildConstraintIdentityKey(
                        "UNIQUE",
                        combine(
                                tableName,
                                columns
                        )
                );

        return generate(
                readableName,
                constraintIdentityKey,
                dialect
        );
    }

    public String foreignKey(
            String tableName,
            List<String> localColumns,
            String referencedTable,
            SqlDialect dialect
    ) {
        requireName(tableName, "tableName");
        requireColumns(localColumns);
        requireName(
                referencedTable,
                "referencedTable"
        );
        Objects.requireNonNull(dialect);

        String readableName =
                "fk_"
                        + tableName
                        + "_"
                        + String.join(
                        "_",
                        localColumns
                )
                        + "_"
                        + referencedTable;

        String constraintIdentityKey =
                buildConstraintIdentityKey(
                        "FK",
                        combine(
                                tableName,
                                localColumns,
                                referencedTable
                        )
                );

        return generate(
                readableName,
                constraintIdentityKey,
                dialect
        );
    }

    public String check(
            String tableName,
            int index,
            SqlDialect dialect
    ) {
        requireName(tableName, "tableName");
        Objects.requireNonNull(dialect);

        if (index < 1) {
            throw new IllegalArgumentException(
                    "CHECK constraint index must be 1 or greater."
            );
        }

        String readableName =
                "ck_"
                        + tableName
                        + "_"
                        + index;

        String constraintIdentityKey =
                buildConstraintIdentityKey(
                        "CHECK",
                        List.of(
                                tableName,
                                String.valueOf(index)
                        )
                );

        return generate(
                readableName,
                constraintIdentityKey,
                dialect
        );
    }

    /*
     * =========================================================
     * Identity
     * =========================================================
     */

    String buildConstraintIdentityKey(
            String constraintType,
            List<String> components
    ) {
        requireName(
                constraintType,
                "constraintType"
        );

        Objects.requireNonNull(
                components,
                "components must not be null."
        );

        StringBuilder builder =
                new StringBuilder();

        appendIdentityComponent(
                builder,
                constraintType
        );

        for (String component : components) {
            requireName(
                    component,
                    "identity component"
            );

            appendIdentityComponent(
                    builder,
                    component
            );
        }

        return builder.toString();
    }

    private void appendIdentityComponent(
            StringBuilder builder,
            String value
    ) {
        builder
                .append(value.length())
                .append(':')
                .append(value)
                .append('|');
    }

    /*
     * =========================================================
     * Hash
     * =========================================================
     */

    String shortHash(
            String constraintIdentityKey
    ) {
        Objects.requireNonNull(
                constraintIdentityKey,
                "constraintIdentityKey must not be null."
        );

        try {
            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );

            byte[] hash =
                    digest.digest(
                            constraintIdentityKey
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );

            return HexFormat.of()
                    .formatHex(hash)
                    .substring(
                            0,
                            HASH_LENGTH
                    );

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is not available.",
                    e
            );
        }
    }

    /*
     * =========================================================
     * Final Name
     * =========================================================
     */

    String generate(
            String readableName,
            String constraintIdentityKey,
            SqlDialect dialect
    ) {
        requireName(
                readableName,
                "readableName"
        );

        Objects.requireNonNull(
                constraintIdentityKey
        );

        Objects.requireNonNull(
                dialect
        );

        SqlDialectProperties properties =
                dialect.properties();

        String hash =
                shortHash(
                        constraintIdentityKey
                );

        String hashSuffix =
                "_" + hash;

        int hashSuffixLength =
                measure(
                        hashSuffix,
                        properties.identifierLengthUnit()
                );

        int availableReadableLength =
                properties.maxIdentifierLength()
                        - hashSuffixLength;

        if (availableReadableLength <= 0) {
            throw new IllegalStateException(
                    "The dialect identifier length is too short to hold the hash."
            );
        }

        String fittedReadableName =
                truncate(
                        readableName,
                        availableReadableLength,
                        properties.identifierLengthUnit()
                );

        return fittedReadableName
                + hashSuffix;
    }

    /*
     * =========================================================
     * Identifier Length
     * =========================================================
     */

    private int measure(
            String value,
            IdentifierLengthUnit unit
    ) {
        return switch (unit) {

            case BYTE ->
                    value.getBytes(
                            StandardCharsets.UTF_8
                    ).length;

            case CHARACTER ->
                    value.codePointCount(
                            0,
                            value.length()
                    );
        };
    }

    private String truncate(
            String value,
            int maxLength,
            IdentifierLengthUnit unit
    ) {
        if (measure(value, unit)
                <= maxLength) {

            return value;
        }

        StringBuilder result =
                new StringBuilder();

        int usedLength = 0;

        for (int offset = 0;
             offset < value.length();) {

            int codePoint =
                    value.codePointAt(offset);

            String current =
                    new String(
                            Character.toChars(
                                    codePoint
                            )
                    );

            int currentLength =
                    measure(
                            current,
                            unit
                    );

            if (usedLength
                    + currentLength
                    > maxLength) {

                break;
            }

            result.appendCodePoint(
                    codePoint
            );

            usedLength +=
                    currentLength;

            offset +=
                    Character.charCount(
                            codePoint
                    );
        }

        return result.toString();
    }

    /*
     * =========================================================
     * Components
     * =========================================================
     */

    private List<String> combine(
            String tableName,
            List<String> columns
    ) {
        java.util.ArrayList<String> result =
                new java.util.ArrayList<>();

        result.add(tableName);
        result.addAll(columns);

        return List.copyOf(result);
    }

    private List<String> combine(
            String tableName,
            List<String> columns,
            String referencedTable
    ) {
        java.util.ArrayList<String> result =
                new java.util.ArrayList<>();

        result.add(tableName);
        result.addAll(columns);
        result.add(referencedTable);

        return List.copyOf(result);
    }

    /*
     * =========================================================
     * Validation
     * =========================================================
     */

    private void requireColumns(
            List<String> columns
    ) {
        Objects.requireNonNull(
                columns,
                "columns must not be null."
        );

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "A constraint needs at least one column."
            );
        }

        for (String column : columns) {
            requireName(
                    column,
                    "column"
            );
        }
    }

    private void requireName(
            String value,
            String fieldName
    ) {
        Objects.requireNonNull(
                value,
                fieldName + " must not be null."
        );

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName
                            + " must not be blank."
            );
        }
    }
}
