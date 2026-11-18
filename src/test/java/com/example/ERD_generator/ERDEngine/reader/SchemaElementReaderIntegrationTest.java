package com.example.ERD_generator.ERDEngine.reader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;

@Transactional
@DisplayName("스키마 요소 조회 (DB 연동)")
class SchemaElementReaderIntegrationTest extends AbstractIntegrationTest {

    private static final Long WORKSPACE_ID = 102L;

    @Autowired
    private SchemaElementReader reader;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    private MockedStatic<SecurityUtil> security;

    @BeforeEach
    void setUp() {
        security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(WORKSPACE_ID);
    }

    @AfterEach
    void tearDown() {
        security.close();
    }

    @Test
    @DisplayName("Attribute의 최상위 owner를 조회한다")
    void getAttributeOwner() {
        EntityType user = new EntityType("User", WORKSPACE_ID);
        CompositeAttribute address = new CompositeAttribute("Address", WORKSPACE_ID);
        SingleAttribute city = new SingleAttribute("City", WORKSPACE_ID, AttributeType.VARCHAR);
        address.addChild(city);
        user.addAttribute(address);
        entityTypeRepository.saveAndFlush(user);

        SchemaElement owner = reader.getAttributeOwner(city.getId());

        assertThat(owner.getId()).isEqualTo(user.getId());
        assertThat(owner.getName()).isEqualTo("User");
    }
}
