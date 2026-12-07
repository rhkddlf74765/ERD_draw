package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@UnitTest
@DisplayName("스키마 테이블")
public class SchemaTableTest {
    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }

    @Test
    @DisplayName("같은 테이블 안에서는 컬럼명이 중복되면 안 된다")
    void addColumn_duplicateName_throws() {
        SchemaTable table = new SchemaTable("member", 1L);

        table.addColumn(new SchemaColumn("member_id", anyType()));

        assertThatThrownBy(() -> table.addColumn(new SchemaColumn("member_id", anyType())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate column name")
                .hasMessageContaining("member_id");
    }

    @Test
    @DisplayName("PK 그룹을 설정하면 getPrimaryKeys가 순서를 유지해서 반환한다")
    void setPrimaryKeyGroup_exposesOrderedPrimaryKeys() {
        SchemaTable table = new SchemaTable("order_item", 1L);

        SchemaColumn orderId = new SchemaColumn("order_id", anyType());
        SchemaColumn lineNo = new SchemaColumn("line_no", anyType());
        SchemaColumn name = new SchemaColumn("item_name", anyType());

        table.addColumn(orderId);
        table.addColumn(lineNo);
        table.addColumn(name);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_order_item");
        table.setPrimaryKeyGroup(pkGroup);
        pkGroup.addColumn(orderId);
        pkGroup.addColumn(lineNo);

        assertThat(table.hasPrimaryKey()).isTrue();
        assertThat(table.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("order_id", "line_no");
    }

    @Test
    @DisplayName("PK 그룹에서 사용 중인 컬럼은 바로 삭제할 수 없다")
    void removeColumn_usedInPrimaryKey_throws() {
        SchemaTable table = new SchemaTable("order_item", 1L);

        SchemaColumn orderId = new SchemaColumn("order_id", anyType());
        SchemaColumn lineNo = new SchemaColumn("line_no", anyType());

        table.addColumn(orderId);
        table.addColumn(lineNo);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_order_item");
        table.setPrimaryKeyGroup(pkGroup);
        pkGroup.addColumn(orderId);

        assertThatThrownBy(() -> table.removeColumn(orderId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Remove the column from its group");
    }

    @Test
    @DisplayName("컬럼명으로 컬럼을 조회할 수 있다")
    void getColumnByName_returnsColumn() {
        SchemaTable table = new SchemaTable("member", 1L);

        SchemaColumn id = new SchemaColumn("member_id", anyType());
        SchemaColumn email = new SchemaColumn("email", anyType());

        table.addColumn(id);
        table.addColumn(email);

        SchemaColumn found = table.getColumnByName("email");

        assertThat(found).isNotNull();
        assertThat(found.getName()).isEqualTo("email");
    }

    @Test
    @DisplayName("standalone 컬럼은 composite group에 속하지 않은 컬럼만 반환한다")
    void getStandaloneColumns_excludesCompositeMembers() {
        SchemaTable table = new SchemaTable("address_book", 1L);

        SchemaColumn id = new SchemaColumn("id", anyType());
        SchemaColumn city = new SchemaColumn("city", anyType());
        SchemaColumn street = new SchemaColumn("street", anyType());

        table.addColumn(id);
        table.addColumn(city);
        table.addColumn(street);

        var compositeGroup = new com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup("address");
        table.addCompositeColumnGroup(compositeGroup);
        compositeGroup.addColumn(city);
        compositeGroup.addColumn(street);

        List<SchemaColumn> standalone = table.getStandaloneColumns();

        assertThat(standalone)
                .extracting(SchemaColumn::getName)
                .containsExactly("id");
    }
}
