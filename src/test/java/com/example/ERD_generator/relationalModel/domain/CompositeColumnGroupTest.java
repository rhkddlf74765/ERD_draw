package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("복합 컬럼 그룹")
public class CompositeColumnGroupTest {

    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }

    @Test
    @DisplayName("Composite 그룹은 구성 컬럼의 순서를 유지한다")
    void addColumn_keepsOrder() {
        SchemaTable table = new SchemaTable("address_book", 1L);

        SchemaColumn city = new SchemaColumn("city", anyType());
        SchemaColumn street = new SchemaColumn("street", anyType());

        table.addColumn(city);
        table.addColumn(street);

        CompositeColumnGroup group = new CompositeColumnGroup("address");
        group.attachToTable(table);

        group.addColumn(city);
        group.addColumn(street);

        assertThat(group.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("city", "street");

        assertThat(group.getMembers())
                .extracting(CompositeColumnMember::getPosition)
                .containsExactly(0, 1);
    }

    @Test
    @DisplayName("다른 테이블 컬럼은 Composite 그룹에 들어갈 수 없다")
    void addColumn_otherTableColumn_throws() {
        SchemaTable tableA = new SchemaTable("address_book", 1L);
        SchemaTable tableB = new SchemaTable("member", 1L);

        SchemaColumn city = new SchemaColumn("city", anyType());
        tableB.addColumn(city);

        CompositeColumnGroup group = new CompositeColumnGroup("address");
        group.attachToTable(tableA);

        assertThatThrownBy(() -> group.addColumn(city))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("columns of one table");
    }

}
