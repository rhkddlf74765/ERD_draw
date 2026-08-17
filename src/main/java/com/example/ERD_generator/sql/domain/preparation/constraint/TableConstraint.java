package com.example.ERD_generator.sql.domain.preparation.constraint;

import java.util.Set;

public interface TableConstraint{

    void validateAgainst(
            Set<String> tableColumnNames
    );

}
