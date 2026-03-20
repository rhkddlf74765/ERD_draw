package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.Repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.Service.EntityTypeService;
import com.example.ERD_generator.common.type.AttributeType;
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

    @Test
    @DisplayName("EntityType에 Attritube 추가 및 조회 테스트")
    void addAttributeToEntityTypeTest() {
        try (MockedStatic<SecurityUtil> mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class)) {
            mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

            // 1. Given: EntityType 준비
            String entityName = "OrderTable";
            EntityType entityType = new EntityType(entityName, mockedUserId);
            entityType.setId(entityId);

            // 2. Given: 추가할 Attribute 준비 (객체 생성)
            // Attribute가 EntityType을 참조하는 구조라면 생성자나 setter로 연결
            Attribute attr1 = new SingleAttribute("order_id", mockedUserId, AttributeType.INT); // PK 여부 포함 예시
            Attribute attr2 = new CompositeAttribute("composite", mockedUserId);
            Attribute attr3 = new MultiAttribute("Multi", mockedUserId, AttributeType.BIGINT);

            // 3. When: 서비스 레이어 혹은 도메인 로직을 통해 Attribute 추가
            // 가정: entityTypeService에 addAttribute 메서드가 있거나,
            // createEntityType 시점에 정보를 같이 넘긴다고 가정
            entityType.addAttribute(attr1);
            entityType.addAttribute(attr2);

            // 레포지토리 조회 Mocking (조회 시점에 연관된 Attribute가 같이 나와야 함)
            when(entityTypeRepository.findByIdAndUserIdwithAttrs(entityId, mockedUserId))
                    .thenReturn(Optional.of(entityType));

            // 4. Then: 조회 결과 검증
            EntityType result = entityTypeService.getEntityType(entityId);

            assertNotNull(result);
            assertEquals(2, result.getAttributes().size()); // 2개의 속성이 잘 들어있는가?
            assertEquals("order_id", result.getAttributes().get(0).getName());

            verify(entityTypeRepository, times(1)).findByIdAndUserIdwithAttrs(entityId, mockedUserId);
        }
    }



}
