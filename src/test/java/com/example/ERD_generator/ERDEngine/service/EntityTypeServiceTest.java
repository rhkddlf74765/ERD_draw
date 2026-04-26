package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@Transactional
public class EntityTypeServiceTest extends AbstractintegrationTest {

    @Autowired
    private EntityTypeService entityTypeService;

    private final Long TEST_USER_ID = 1L;

    @Test
    @DisplayName("EntityType 생성 및 저장 테스트")
    void createEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(TEST_USER_ID);

            EntityType entity = entityTypeService.createEntityType("User");

            assertThat(entity.getId()).isNotNull();
            assertThat(entity.getName()).isEqualTo("User");
            assertThat(entity.getWorkspaceId()).isEqualTo(TEST_USER_ID);
        }
    }

    @Test
    @DisplayName("EntityType 이름 수정 테스트")
    void updateEntityTypeNameTest() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(TEST_USER_ID);

            EntityType entity = entityTypeService.createEntityType("User");
            entityTypeService.updateEntityTypeName(entity.getId(), "Member");

            EntityType updated = entityTypeService.getEntityType(entity.getId());
            assertThat(updated.getName()).isEqualTo("Member");
        }
    }

}
