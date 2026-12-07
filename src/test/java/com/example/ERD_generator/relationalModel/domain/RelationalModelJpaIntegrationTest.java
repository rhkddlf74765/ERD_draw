package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.*;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("관계형 모델 저장과 조회 (DB 연동)")
public class RelationalModelJpaIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager em;

    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }

    @Test
    @DisplayName("SchemaTable + SchemaColumn + PrimaryKeyGroup이 PostgreSQL에 정상 저장/조회된다")
    void persistAndLoad_tableWithCompositePrimaryKey() {
        SchemaTable table = new SchemaTable("order_item", TestWorkspaces.create(em));

        SchemaColumn orderId = new SchemaColumn("order_id", anyType());
        SchemaColumn lineNo = new SchemaColumn("line_no", anyType());
        SchemaColumn itemName = new SchemaColumn("item_name", anyType());

        table.addColumn(orderId);
        table.addColumn(lineNo);
        table.addColumn(itemName);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_order_item");
        table.setPrimaryKeyGroup(pkGroup);
        pkGroup.addColumn(orderId);
        pkGroup.addColumn(lineNo);

        em.persist(table);
        em.flush();
        em.clear();

        SchemaTable loaded = em.createQuery("""
                select t
                from SchemaTable t
                where t.tableName = :tableName
                """, SchemaTable.class)
                .setParameter("tableName", "order_item")
                .getSingleResult();

        assertThat(loaded.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactlyInAnyOrder("order_id", "line_no", "item_name");

        assertThat(loaded.getPrimaryKeyGroup()).isNotNull();
        assertThat(loaded.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("order_id", "line_no");
    }

    @Test
    @DisplayName("ForeignKeyColumnGroup과 member 매핑이 PostgreSQL에서 순서를 유지한 채 저장/조회된다")
    void persistAndLoad_foreignKeyGroup() {
        Long workspaceId = TestWorkspaces.create(em);
        SchemaTable parent = new SchemaTable("orders", workspaceId);

        SchemaColumn parentOrderId = new SchemaColumn("order_id", anyType());
        SchemaColumn parentLineNo = new SchemaColumn("line_no", anyType());
        SchemaColumn parentName = new SchemaColumn("order_name", anyType());

        parent.addColumn(parentOrderId);
        parent.addColumn(parentLineNo);
        parent.addColumn(parentName);

        PrimaryKeyGroup parentPk = new PrimaryKeyGroup("PK_orders");
        parent.setPrimaryKeyGroup(parentPk);
        parentPk.addColumn(parentOrderId);
        parentPk.addColumn(parentLineNo);

        em.persist(parent);
        em.flush();

        SchemaTable child = new SchemaTable("order_item", workspaceId);

        SchemaColumn childId = new SchemaColumn("id", anyType());
        SchemaColumn childOrderId = new SchemaColumn("order_id", anyType());
        SchemaColumn childLineNo = new SchemaColumn("line_no", anyType());

        child.addColumn(childId);
        child.addColumn(childOrderId);
        child.addColumn(childLineNo);

        PrimaryKeyGroup childPk = new PrimaryKeyGroup("PK_order_item");
        child.setPrimaryKeyGroup(childPk);
        childPk.addColumn(childId);

        ForeignKeyColumnGroup fkGroup =
                new ForeignKeyColumnGroup("FK_order_item_orders", parent);
        child.addForeignKeyColumnGroup(fkGroup);
        fkGroup.addColumnPair(childOrderId, parentOrderId);
        fkGroup.addColumnPair(childLineNo, parentLineNo);

        em.persist(child);
        em.flush();
        em.clear();

        SchemaTable loadedChild = em.createQuery("""
                select t
                from SchemaTable t
                where t.tableName = :tableName
                """, SchemaTable.class)
                .setParameter("tableName", "order_item")
                .getSingleResult();

        assertThat(loadedChild.getForeignKeyColumnGroups()).hasSize(1);

        ForeignKeyColumnGroup loadedFk = loadedChild.getForeignKeyColumnGroups().get(0);

        assertThat(loadedFk.getReferencedTable().getTableName()).isEqualTo("orders");

        assertThat(loadedFk.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("order_id", "line_no");

        assertThat(loadedFk.getMembers())
                .extracting(member -> member.getReferencedColumn().getName())
                .containsExactly("order_id", "line_no");

        assertThat(loadedFk.getMembers())
                .extracting(ForeignKeyColumnMember::getPosition)
                .containsExactly(0, 1);
    }

    @Test
    @DisplayName("CompositeColumnGroup도 PostgreSQL에 정상 저장/조회된다")
    void persistAndLoad_compositeColumnGroup() {
        SchemaTable table = new SchemaTable("address_book", TestWorkspaces.create(em));

        SchemaColumn id = new SchemaColumn("id", anyType());
        SchemaColumn city = new SchemaColumn("city", anyType());
        SchemaColumn street = new SchemaColumn("street", anyType());

        table.addColumn(id);
        table.addColumn(city);
        table.addColumn(street);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_address_book");
        table.setPrimaryKeyGroup(pkGroup);
        pkGroup.addColumn(id);

        CompositeColumnGroup group = new CompositeColumnGroup("address");
        table.addCompositeColumnGroup(group);
        group.addColumn(city);
        group.addColumn(street);

        em.persist(table);
        em.flush();
        em.clear();

        SchemaTable loaded = em.createQuery("""
                select t
                from SchemaTable t
                where t.tableName = :tableName
                """, SchemaTable.class)
                .setParameter("tableName", "address_book")
                .getSingleResult();

        assertThat(loaded.getCompositeColumnGroups()).hasSize(1);

        CompositeColumnGroup loadedGroup = loaded.getCompositeColumnGroups().get(0);

        assertThat(loadedGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("city", "street");
    }

}
