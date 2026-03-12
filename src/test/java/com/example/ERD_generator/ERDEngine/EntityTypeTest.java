package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.Service.EntityTypeService;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EntityTypeTest {

    @Mock
    private EntityTypeRepository entityTypeRepository;

    @InjectMocks
    private EntityTypeService entityTypeService;

    private EntityType savedEntity;
    private final Long mockedUserId = 1L;
    private final Long entityId = 200L;

    @BeforeEach
    void setUp() {
        savedEntity = new EntityType("init", mockedUserId);
        savedEntity.setId(entityId);
    }

    @Test
    @DisplayName("EntityType 생성 테스트")
    public void createEntityTypeTest() {

        // SecurityUtil의 정적 메서드 Mocking
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            String entityName = "UserTable";
            EntityType mockEntity = new EntityType(entityName, mockedUserId);

            when(entityTypeRepository.save(any(EntityType.class))).thenReturn(mockEntity);

            EntityType result = entityTypeService.createEntityType(entityName);

            assertNotNull(result);
            assertEquals(entityName, result.getName());
            verify(entityTypeRepository, times(1)).save(any(EntityType.class));
        }
    }

    @Test
    @DisplayName("EntityType 삭제 테스트")
    public void deleteEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            when(entityTypeRepository.findByIdAndUserIdwithAttrs(entityId, mockedUserId))
                    .thenReturn(Optional.of(savedEntity));

            entityTypeService.deleteEntityType(entityId);

            verify(entityTypeRepository, times(1)).findByIdAndUserIdwithAttrs(entityId, mockedUserId);

            verify(entityTypeRepository, times(1)).delete(savedEntity);
        }
    }

    @Test
    @DisplayName("EntityType 업데이트 테스트")
    public void updateEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            when(entityTypeRepository.findByIdAndUserIdwithAttrs(entityId, mockedUserId))
                    .thenReturn(Optional.of(savedEntity));

            entityTypeService.updateEntityTypeName(entityId, "new name");

            assertEquals("new name", savedEntity.getName());
            assertEquals(mockedUserId, savedEntity.getUserId());
        }
    }

    @Test
    @DisplayName("EntityType 조회 테스트")
    public void getEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            when(entityTypeRepository.findByIdAndUserIdwithAttrs(entityId, mockedUserId))
                    .thenReturn(Optional.of(savedEntity));

            EntityType result = entityTypeService.getEntityType(entityId);

            assertNotNull(result);
            assertEquals(entityId, result.getId());
            assertEquals(mockedUserId, result.getUserId());
            verify(entityTypeRepository, times(1)).findByIdAndUserIdwithAttrs(entityId, mockedUserId);
        }
    }

    @Test
    @DisplayName("EntityType 조회 실패 테스트")
    public void getEntityTypeFailTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            when(entityTypeRepository.findByIdAndUserIdwithAttrs(99999L, mockedUserId))
                    .thenReturn(Optional.empty());
            assertThrows(IllegalArgumentException.class, () -> entityTypeService.getEntityType(99999L));
        }
    }

    @Test
    @DisplayName("유저의 모든 EntityType 조회")
    void getAllEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            when(entityTypeRepository.findAllByUserId(mockedUserId))
                    .thenReturn(List.of(savedEntity));

            List<EntityType> result = entityTypeService.getAllEntityTypes(mockedUserId);

            assertNotNull(result);
            assertEquals(1, result.size());

        }
    }



}
