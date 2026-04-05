package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerator;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SqlGeneratorTest {

    private SqlGenerator generator;
    private MysqlDialect dialect;

    @BeforeEach
    void setUp() {
        generator = new SqlGenerator();
        dialect = new MysqlDialect();
    }

    @Test
    @DisplayName("단일 컬럼 UNIQUE와 DEFAULT, NOT NULL을 컬럼 정의로 생성한다")
    void generate_singleColumnConstraints() {
        SchemaTable table = new SchemaTable("member", 1L);

        SchemaColumn id = new SchemaColumn("id", AttributeType.BIGINT);
        SchemaColumn email = new SchemaColumn("email", AttributeType.VARCHAR);
        SchemaColumn status = new SchemaColumn("status", AttributeType.VARCHAR);

        email.addConstraint(ConstraintFactory.createConstraint(ConstraintType.UNIQUE_KEY, null));
        email.addConstraint(ConstraintFactory.createConstraint(ConstraintType.NOT_NULL, null));
        status.addConstraint(ConstraintFactory.createConstraint(ConstraintType.DEFAULT, "ACTIVE"));

        table.addColumn(id);
        table.addColumn(email);
        table.addColumn(status);

        PrimaryKeyGroup pk = new PrimaryKeyGroup("PK_member");
        table.setPrimaryKeyGroup(pk);
        pk.addColumn(id);

        SqlScript script = generator.generate(new SqlGenerationContext(table, dialect));
        String sql = script.toSql();

        assertThat(sql)
                .contains("`email` VARCHAR(255) NOT NULL UNIQUE")
                .contains("`status` VARCHAR(255) DEFAULT 'ACTIVE'")
                .contains("CONSTRAINT `PK_member` PRIMARY KEY (`id`)");
    }

    @Test
    @DisplayName("CompositeColumnGroup은 복합 UNIQUE 제약으로 생성된다")
    void generate_compositeUniqueConstraint() {
        SchemaTable table = new SchemaTable("project", 1L);

        SchemaColumn id = new SchemaColumn("id", AttributeType.BIGINT);
        SchemaColumn ownerId = new SchemaColumn("owner_id", AttributeType.BIGINT);
        SchemaColumn code = new SchemaColumn("code", AttributeType.VARCHAR);

        table.addColumn(id);
        table.addColumn(ownerId);
        table.addColumn(code);

        PrimaryKeyGroup pk = new PrimaryKeyGroup("PK_project");
        table.setPrimaryKeyGroup(pk);
        pk.addColumn(id);

        CompositeColumnGroup uniqueGroup = new CompositeColumnGroup("UQ_project_owner_code");
        table.addCompositeColumnGroup(uniqueGroup);
        uniqueGroup.addColumn(ownerId);
        uniqueGroup.addColumn(code);

        SqlScript script = generator.generate(new SqlGenerationContext(table, dialect));
        String sql = script.toSql();

        assertThat(sql)
                .contains("CONSTRAINT `UQ_project_owner_code` UNIQUE (`owner_id`, `code`)");
    }

    @Test
    @DisplayName("ForeignKeyColumnGroup은 ALTER TABLE FOREIGN KEY 구문으로 생성된다")
    void generate_foreignKeyStatement() {
        SchemaTable parent = new SchemaTable("orders", 1L);
        SchemaColumn parentId = new SchemaColumn("id", AttributeType.BIGINT);
        parent.addColumn(parentId);

        PrimaryKeyGroup parentPk = new PrimaryKeyGroup("PK_orders");
        parent.setPrimaryKeyGroup(parentPk);
        parentPk.addColumn(parentId);

        SchemaTable child = new SchemaTable("order_item", 1L);
        SchemaColumn childId = new SchemaColumn("id", AttributeType.BIGINT);
        SchemaColumn orderId = new SchemaColumn("order_id", AttributeType.BIGINT);

        child.addColumn(childId);
        child.addColumn(orderId);

        PrimaryKeyGroup childPk = new PrimaryKeyGroup("PK_order_item");
        child.setPrimaryKeyGroup(childPk);
        childPk.addColumn(childId);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_order_item_orders", parent);
        child.addForeignKeyColumnGroup(fkGroup);
        fkGroup.addColumnPair(orderId, parentId);

        SqlScript script = generator.generate(new SqlGenerationContext(child, dialect));
        String sql = script.toSql();

        assertThat(sql)
                .contains("ALTER TABLE `order_item` ADD CONSTRAINT `FK_order_item_orders`")
                .contains("FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`);");
    }
}
