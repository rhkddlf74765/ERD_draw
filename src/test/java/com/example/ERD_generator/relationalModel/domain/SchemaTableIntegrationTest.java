package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@DisplayName("스키마 테이블 저장과 조회 (DB 연동)")
public class SchemaTableIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager em;

    /**
     * SchemaTable을 DB에 저장하고 다시 읽어왔을 때, 컬럼들과 PK 그룹 정보가 유지되어야 한다.
     */
    @Test
    @DisplayName("SchemaTable 저장 후 조회 시 PK 그룹과 컬럼 순서가 유지된다")
    void persistAndLoad_primaryKeyGroup_orderIsPreserved() {
        // 1. 테스트용 SchemaTable 생성
        // 2. 실제 컬럼 3개 생성 후 테이블에 등록
        // 3. PrimaryKeyGroup 생성 후 order_id, line_no를 PK로 지정
        // 4. EntityManager.persist + flush로 DB에 실제 저장
        // 5. clear로 영속성 컨텍스트를 비워 DB 재조회 강제
        // 6. DB에서 다시 조회한 테이블에 컬럼 3개가 모두 존재하는지 확인
        // 7. PK 그룹이 존재하는지, PK 컬럼 순서가 유지되는지 확인

        // 테이블 생성
        SchemaTable table = new SchemaTable("order_item", TestWorkspaces.create(em));

        // 컬럼 추가
        SchemaColumn orderId = new SchemaColumn("order_id", AttributeType.INT);
        SchemaColumn lineNo = new SchemaColumn("line_no", AttributeType.INT);
        SchemaColumn itemName = new SchemaColumn("item_name", AttributeType.VARCHAR);

        table.addColumn(orderId);
        table.addColumn(lineNo);
        table.addColumn(itemName);

        // PK 그룹 형성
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

        assertThat(loaded.hasPrimaryKey()).isTrue();
        assertThat(loaded.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("order_id", "line_no");
    }

    @Test
    @DisplayName("SchemaTable 저장 후 조회 시 FK 그룹과 Composite 그룹이 유지된다")
    void persistAndLoad_foreignKeyGroup_and_compositeGroup() {
        // 1. 부모 테이블 orders 생성
        // 2. 부모 컬럼(id, code) 등록 후 id를 PK로 지정
        // 3. 부모 테이블을 먼저 DB에 저장
        // 4. 자식 테이블 order_item 생성
        // 5. 자식 컬럼(child_id, orders.id, tenant_id) 등록
        // 6. child_id를 자식 PK로 설정
        // 7. orders.id -> orders.id 참조를 나타내는 FK 그룹 생성
        // 8. orders.id + tenant_id를 묶는 Composite 그룹 생성
        // 9. 자식 테이블을 DB에 저장하고 flush/clear 수행
        // 10. DB에서 다시 조회한 후 컬럼, FK 그룹, Composite 그룹이 모두 유지되는지 확인

        Long workspaceId = TestWorkspaces.create(em);
        SchemaTable parent = new SchemaTable("orders", workspaceId);

        SchemaColumn parentId = new SchemaColumn("id", AttributeType.INT);
        SchemaColumn parentCode = new SchemaColumn("code", AttributeType.VARCHAR);

        parent.addColumn(parentId);
        parent.addColumn(parentCode);

        PrimaryKeyGroup parentPk = new PrimaryKeyGroup("PK_orders");
        parent.setPrimaryKeyGroup(parentPk);
        parentPk.addColumn(parentId);

        em.persist(parent);
        em.flush();

        SchemaTable child = new SchemaTable("order_item", workspaceId);

        SchemaColumn childId = new SchemaColumn("child_id", AttributeType.INT);
        SchemaColumn orderId = new SchemaColumn("orders.id", AttributeType.INT);
        SchemaColumn tenantId = new SchemaColumn("tenant_id", AttributeType.INT);

        child.addColumn(childId);
        child.addColumn(orderId);
        child.addColumn(tenantId);

        PrimaryKeyGroup childPk = new PrimaryKeyGroup("PK_order_item");
        child.setPrimaryKeyGroup(childPk);
        childPk.addColumn(childId);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_order_item_orders", parent);
        child.addForeignKeyColumnGroup(fkGroup);
        fkGroup.addColumnPair(orderId, parentId);

        CompositeColumnGroup compositeGroup = new CompositeColumnGroup("UQ_order_item_order_tenant");
        child.addCompositeColumnGroup(compositeGroup);
        compositeGroup.addColumn(orderId);
        compositeGroup.addColumn(tenantId);

        em.persist(child);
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
                .containsExactlyInAnyOrder("child_id", "orders.id", "tenant_id");

        assertThat(loaded.getForeignKeyColumnGroups()).hasSize(1);
        ForeignKeyColumnGroup loadedFkGroup = loaded.getForeignKeyColumnGroups().get(0);

        assertThat(loadedFkGroup.getReferencedTable().getTableName()).isEqualTo("orders");
        assertThat(loadedFkGroup.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("orders.id");

        assertThat(loaded.getCompositeColumnGroups()).hasSize(1);
        CompositeColumnGroup loadedCompositeGroup = loaded.getCompositeColumnGroups().get(0);

        assertThat(loadedCompositeGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("orders.id", "tenant_id");
    }
}
