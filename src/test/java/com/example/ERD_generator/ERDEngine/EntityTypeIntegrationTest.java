package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.service.EntityTypeService;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import(EntityTypeService.class)
@Transactional
public class EntityTypeIntegrationTest extends AbstractintegrationTest {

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
