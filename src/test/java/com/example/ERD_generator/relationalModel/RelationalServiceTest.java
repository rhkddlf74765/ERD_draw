package com.example.ERD_generator.relationalModel;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaColumnRepository;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("관계형 모델 서비스")
public class RelationalServiceTest {
    @Mock
    private SchemaTableRepository tableRepository;

    @Mock
    private SchemaColumnRepository columnRepository;

    @InjectMocks
    private RelationalService relationalService;

    private static final Long WORKSPACE_ID = 1L;

    @Test
    @DisplayName("새로운 테이블을 주어진 작업 공간에 생성하고 저장한다")
    void createTable_Success() {
        // given
        SchemaTable table = new SchemaTable("UserTable", WORKSPACE_ID);
        when(tableRepository.save(any(SchemaTable.class))).thenReturn(table);

        // when
        SchemaTable result = relationalService.createTable("UserTable", WORKSPACE_ID);

        // then
        assertThat(result.getTableName()).isEqualTo("UserTable");
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        verify(tableRepository, times(1)).save(any(SchemaTable.class));
    }

    @Test
    @DisplayName("테이블에 중복된 이름의 컬럼을 추가하면 예외가 발생한다")
    void addColumn_DuplicateName_ThrowsException() {
        SchemaTable table = new SchemaTable("Member", WORKSPACE_ID);
        SchemaColumn col1 = new SchemaColumn("email", AttributeType.INT);
        table.addColumn(col1);

        SchemaColumn col2 = new SchemaColumn("email", AttributeType.INT);

        assertThrows(IllegalArgumentException.class, () -> {
            table.addColumn(col2);
        });
    }

//    @Test
//    @DisplayName("FK 제약조건이 포함된 컬럼 생성을 검증한다")
//    void createFk_ShouldIncludeConstraints() {
//        // Given
//        SchemaTable parentTable = new SchemaTable("Parent", WORKSPACE_ID);
//        parentTable.setId(100L);
//        SchemaColumn parentPk = new SchemaColumn("id", AttributeType.INT);
//        parentPk.setId(200L);
//
//        // When
//        SchemaColumn fkColumn = relationalService.createFk(parentTable, parentPk, true, true);
//
//        // Then
//        assertThat(fkColumn.getType()).isEqualTo(AttributeType.INT);
//        assertThat(fkColumn.hasConstraint(ConstraintType.FOREIGN_KEY)).isTrue();
//        assertThat(fkColumn.hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();
//        assertThat(fkColumn.hasConstraint(ConstraintType.NOT_NULL)).isTrue();
//    }
}
