package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.Service.EntityTypeService;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.jdbc.DataJdbcTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(includeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = {EntityTypeRepository.class} // 사용할 리포지토리만 딱 집어넣기
))
@Import(EntityTypeService.class)
@Transactional
public class EntityTypeIntegrationTest {

    @Autowired
    EntityTypeRepository entityTypeRepository;

    @Autowired
    EntityTypeService entityTypeService;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;

    private final Long mockedUserId = 100L;

    @BeforeEach
    void setUp() {
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("create test")
    void createAndSaveTest() {
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

        String name = "real";

        EntityType e = entityTypeService.createEntityType(name);

        Optional<EntityType> found = entityTypeRepository.findById(e.getId());

        assertTrue(found.isPresent());
        assertEquals(name, found.get().getName());
        assertEquals(e.getId(), found.get().getId());
    }

}
