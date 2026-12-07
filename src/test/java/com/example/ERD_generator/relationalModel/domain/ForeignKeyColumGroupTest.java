package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("외래 키 컬럼 그룹")
public class ForeignKeyColumGroupTest {

    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }

    @Test
    @DisplayName("FK 그룹은 로컬/참조 컬럼 쌍의 순서를 유지한다")
    void addColumnPair_keepsOrder() {
        SchemaTable parent = new SchemaTable("orders", 1L);
        SchemaTable child = new SchemaTable("order_item", 1L);

        SchemaColumn parentOrderId = new SchemaColumn("order_id", anyType());
        SchemaColumn parentLineNo = new SchemaColumn("line_no", anyType());
        parent.addColumn(parentOrderId);
        parent.addColumn(parentLineNo);

        SchemaColumn childOrderId = new SchemaColumn("order_id", anyType());
        SchemaColumn childLineNo = new SchemaColumn("line_no", anyType());
        child.addColumn(childOrderId);
        child.addColumn(childLineNo);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_order_item_orders", parent);
        fkGroup.attachToTable(child);

        fkGroup.addColumnPair(childOrderId, parentOrderId);
        fkGroup.addColumnPair(childLineNo, parentLineNo);

        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("order_id", "line_no");

        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getReferencedColumn().getName())
                .containsExactly("order_id", "line_no");

        assertThat(fkGroup.getMembers())
                .extracting(ForeignKeyColumnMember::getPosition)
                .containsExactly(0, 1);
    }

    @Test
    @DisplayName("FK의 로컬 컬럼은 반드시 소유 테이블 컬럼이어야 한다")
    void addColumnPair_localColumnFromAnotherTable_throws() {
        SchemaTable parent = new SchemaTable("member", 1L);
        SchemaTable child = new SchemaTable("profile", 1L);
        SchemaTable outsider = new SchemaTable("outsider", 1L);

        SchemaColumn parentId = new SchemaColumn("member_id", anyType());
        parent.addColumn(parentId);

        SchemaColumn wrongLocal = new SchemaColumn("member_id", anyType());
        outsider.addColumn(wrongLocal);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_profile_member", parent);
        fkGroup.attachToTable(child);

        assertThatThrownBy(() -> fkGroup.addColumnPair(wrongLocal, parentId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("local column must belong");
    }

    @Test
    @DisplayName("FK의 참조 컬럼은 반드시 참조 테이블 컬럼이어야 한다")
    void addColumnPair_referencedColumnFromAnotherTable_throws() {
        SchemaTable parent = new SchemaTable("member", 1L);
        SchemaTable child = new SchemaTable("profile", 1L);
        SchemaTable outsider = new SchemaTable("outsider", 1L);

        SchemaColumn localMemberId = new SchemaColumn("member_id", anyType());
        child.addColumn(localMemberId);

        SchemaColumn wrongRef = new SchemaColumn("member_id", anyType());
        outsider.addColumn(wrongRef);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_profile_member", parent);
        fkGroup.attachToTable(child);

        assertThatThrownBy(() -> fkGroup.addColumnPair(localMemberId, wrongRef))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("referenced column must belong");
    }

}
