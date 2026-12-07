package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@UnitTest
@DisplayName("기본 키 그룹")
public class PrimaryKeyGroupTest {

    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }

    @Test
    @DisplayName("PK 그룹은 추가된 순서를 유지한다")
    void addColumn_keepsOrder() {
        SchemaTable table = new SchemaTable("order_item", 1L);

        SchemaColumn orderId = new SchemaColumn("order_id", anyType());
        SchemaColumn lineNo = new SchemaColumn("line_no", anyType());

        table.addColumn(orderId);
        table.addColumn(lineNo);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_order_item");
        pkGroup.attachToTable(table);

        pkGroup.addColumn(orderId);
        pkGroup.addColumn(lineNo);

        assertThat(pkGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("order_id", "line_no");

        assertThat(pkGroup.getMembers())
                .extracting(PrimaryKeyColumnMember::getPosition)
                .containsExactly(0, 1);
    }

    @Test
    @DisplayName("같은 컬럼을 같은 PK 그룹에 중복 추가할 수 없다")
    void addColumn_duplicateColumn_throws() {
        SchemaTable table = new SchemaTable("member", 1L);

        SchemaColumn id = new SchemaColumn("member_id", anyType());
        table.addColumn(id);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_member");
        pkGroup.attachToTable(table);
        pkGroup.addColumn(id);

        assertThatThrownBy(() -> pkGroup.addColumn(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already in this PK group");
    }

    @Test
    @DisplayName("다른 테이블 컬럼은 PK 그룹에 들어갈 수 없다")
    void addColumn_otherTableColumn_throws() {
        SchemaTable member = new SchemaTable("member", 1L);
        SchemaTable order = new SchemaTable("orders", 1L);

        SchemaColumn orderId = new SchemaColumn("order_id", anyType());
        order.addColumn(orderId);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_member");
        pkGroup.attachToTable(member);

        assertThatThrownBy(() -> pkGroup.addColumn(orderId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("columns of one table");
    }

}
