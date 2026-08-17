package com.example.ERD_generator.sql.domain.rendering.table;

import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;

public interface TableRenderer {

    String render(
            SqlPreparationContext.Table table,
            DialectRenderingProfile context
    );
}
