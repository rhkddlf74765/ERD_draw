package com.example.ERD_generator;

import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaColumnRepository;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import com.example.ERD_generator.security.SecurityUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RelationalServiceTest {
    @Mock
    private SchemaTableRepository tableRepository;

    @Mock
    private SchemaColumnRepository columnRepository;

    @InjectMocks
    private RelationalService relationalService;

    private static final Long USER_ID = 1L;

    @Test
    @DisplayName("새로운 테이블을 생성하고 저장한다")
    void createTable_Success() {
        // static method mocking (SecurityUtil)
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(USER_ID);

            SchemaTable table = new SchemaTable("UserTable", USER_ID);
            when(tableRepository.save(any(SchemaTable.class))).thenReturn(table);

            SchemaTable result = relationalService.createTable("UserTable");

            assertThat(result.getTableName()).isEqualTo("UserTable");
            assertThat(result.getUserId()).isEqualTo(USER_ID);
            verify(tableRepository, times(1)).save(any(SchemaTable.class));
        }
    }

    @Test
    @DisplayName("테이블에 중복된 이름의 컬럼을 추가하면 예외가 발생한다")
    void addColumn_DuplicateName_ThrowsException() {
        SchemaTable table = new SchemaTable("Member", USER_ID);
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
//        SchemaTable parentTable = new SchemaTable("Parent", USER_ID);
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

    @Test
    @DisplayName("테이블 삭제 시 존재하지 않는 ID면 예외가 발생한다")
    void deleteTable_NotFound_ThrowsException() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(USER_ID);
            when(tableRepository.findByIdAndUserIdWithColumns(anyLong(), anyLong()))
                    .thenReturn(Optional.empty());

            assertThrows(IllegalArgumentException.class, () -> {
                relationalService.deleteTable(999L);
            });
        }
    }
}
