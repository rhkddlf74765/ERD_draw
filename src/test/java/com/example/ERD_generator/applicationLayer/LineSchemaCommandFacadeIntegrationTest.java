package com.example.ERD_generator.applicationLayer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.text.ParseException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;

//@Transactional
//class LineSchemaCommandFacadeIntegrationTest extends AbstractIntegrationTest {
//
//    @Autowired
//    private LineSchemaCommandFacade facade;
//
//    @Autowired
//    private WorkSpaceLineEditor lineEditor;
//
//    @Autowired
//    private WorkSpaceLineQueryService lineQueryService;
//
//    @Autowired
//    private UserRepository userRepository;
//
//    @Autowired
//    private WorkSpaceRepository workSpaceRepository;
//
//    @Autowired
//    private SchemaElementRepository schemaElementRepository;
//
//    @Autowired
//    private EntityTypeRepository entityTypeRepository;
//
//    @Autowired
//    private AttributeRepository attributeRepository;
//
//    @Autowired
//    private RelationshipRepository relationshipRepository;
//
//    @Autowired
//    private EntityManager entityManager;
//
//    private MockedStatic<SecurityUtil> security;
//
//    private WorkSpace workspace;
//
//    @BeforeEach
//    void setUp() {
//        security = mockStatic(SecurityUtil.class);
//        workspace = createWorkspaceWithInitialLine();
//        security.when(SecurityUtil::getCurrentUserId).thenReturn(workspace.getOwner().getId());
//        security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspace.getId());
//    }
//
//    @AfterEach
//    void tearDown() {
//        security.close();
//    }
//
//    @Test
//    @DisplayName("여러 라인의 create 요청을 처리하고 Attribute를 직전 Entity 라인에 연결한다")
//    void addCreatesSchemaElementsAcrossLines() throws ParseException {
//        WorkSpaceLine entityLine = lineQueryService.findLineByDisplayNumber(workspace.getId(), 0);
//        BoundElement user = addAndBind(entityLine, 0, "Entity User");
//        WorkSpaceLine attributeLine = lineEditor.insertEmptySlotAfter(
//                workspace.getId(),
//                entityLine.getLineId()
//        ).createdBlankLine();
//
//        BoundElement id = addAndBind(attributeLine, 1, "id INT PK");
//
//        EntityType savedUser = entityTypeRepository
//                .findByIdAndWorkspaceIdwithAttrs(user.id(), workspace.getId())
//                .orElseThrow();
//        Attribute savedAttribute = attributeRepository.findById(id.id()).orElseThrow();
//        WorkSpaceLine savedAttributeLine = lineQueryService.findLineById(workspace.getId(), attributeLine.getLineId());
//
//        assertThat(savedUser.getName()).isEqualTo("User");
//        assertThat(savedUser.getAttributes())
//                .extracting(Attribute::getId)
//                .containsExactly(id.id());
//        assertThat(savedAttribute.getName()).isEqualTo("id");
//        assertThat(savedAttributeLine.getSchemaElementId()).isEqualTo(id.id());
//    }
//
//    @Test
//    @DisplayName("기존 라인 update 요청을 처리하고 같은 라인에 갱신된 스키마 요소를 다시 연결한다")
//    void updateChangesBoundSchemaElement() throws ParseException {
//        WorkSpaceLine entityLine = lineQueryService.findLineByDisplayNumber(workspace.getId(), 0);
//        BoundElement user = addAndBind(entityLine, 0, "Entity User");
//
//        SchemaUpdateResult result = updateAndBind(entityLine, 0, "Entity Member");
//
//        EntityType updated = entityTypeRepository.findById(result.createdElementId()).orElseThrow();
//        WorkSpaceLine savedLine = lineQueryService.findLineById(workspace.getId(), entityLine.getLineId());
//
//        assertThat(result.createdElementId()).isEqualTo(user.id());
//        assertThat(result.removedElementIds()).isEmpty();
//        assertThat(updated.getName()).isEqualTo("Member");
//        assertThat(savedLine.getContent()).isEqualTo("Entity Member");
//        assertThat(savedLine.getSchemaElementId()).isEqualTo(user.id());
//    }
//
//    @Test
//    @DisplayName("Entity 삭제 시 소유 Attribute와 참여 Relationship을 cascade 대상으로 수집하고 함께 삭제한다")
//    void deleteCascadesOwnedAttributesAndRelationships() throws ParseException {
//        WorkSpaceLine userLine = lineQueryService.findLineByDisplayNumber(workspace.getId(), 0);
//        BoundElement user = addAndBind(userLine, 0, "Entity User");
//        WorkSpaceLine userIdLine = lineEditor.insertEmptySlotAfter(
//                workspace.getId(),
//                userLine.getLineId()
//        ).createdBlankLine();
//        BoundElement userId = addAndBind(userIdLine, 1, "id INT PK");
//        WorkSpaceLine productLine = lineEditor.insertEmptySlotAfter(
//                workspace.getId(),
//                userIdLine.getLineId()
//        ).createdBlankLine();
//        BoundElement product = addAndBind(productLine, 2, "Entity Product");
//        WorkSpaceLine productIdLine = lineEditor.insertEmptySlotAfter(
//                workspace.getId(),
//                productLine.getLineId()
//        ).createdBlankLine();
//        BoundElement productId = addAndBind(productIdLine, 3, "product_id INT PK");
//        WorkSpaceLine relationLine = lineEditor.insertEmptySlotAfter(
//                workspace.getId(),
//                productIdLine.getLineId()
//        ).createdBlankLine();
//        BoundElement orders = addAndBind(
//                relationLine,
//                4,
//                "Relation Orders [User ONE TOTAL] -- [Product MANY PARTIAL]"
//        );
//
//        SchemaDeleteResult result = facade.delete(workspace.getId(), userLine);
//        entityManager.flush();
//        entityManager.clear();
//
//        assertThat(result.deletedLineIds())
//                .contains(userLine.getLineId(), userIdLine.getLineId(), relationLine.getLineId());
//        assertThat(result.deletedElementIds()).contains(user.id(), userId.id(), orders.id());
//        assertThat(schemaElementRepository.findById(user.id())).isEmpty();
//        assertThat(attributeRepository.findById(userId.id())).isEmpty();
//        assertThat(relationshipRepository.findById(orders.id())).isEmpty();
//        assertThat(schemaElementRepository.findById(product.id())).isPresent();
//        assertThat(attributeRepository.findById(productId.id())).isPresent();
//    }
//
//    private BoundElement addAndBind(WorkSpaceLine line, int lineNumber, String content) throws ParseException {
//        UpsertLineRequest request = request(line.getLineId(), lineNumber, content);
//        SchemaCreateResult result = facade.add(request, line);
//        lineEditor.saveLineContent(line, request.content(), request.indent());
//        lineEditor.attachSchemaElement(line, result.createdElementId(), result.createdElement().type());
//        return new BoundElement(result.createdElementId());
//    }
//
//    private SchemaUpdateResult updateAndBind(WorkSpaceLine line, int lineNumber, String content) throws ParseException {
//        UpsertLineRequest request = request(line.getLineId(), lineNumber, content);
//        SchemaUpdateResult result = facade.update(request, line);
//        lineEditor.saveLineContent(line, request.content(), request.indent());
//        lineEditor.attachSchemaElement(line, result.createdElementId(), result.createdElement().type());
//        return result;
//    }
//
//    private UpsertLineRequest request(String lineId, int lineNumber, String content) {
//        return new UpsertLineRequest(lineId, lineNumber, content, 0);
//    }
//
//    private WorkSpace createWorkspaceWithInitialLine() {
//        User user = User.builder()
//                .email("facade-test@example.com")
//                .password("password")
//                .name("facade-test")
//                .role(Role.USER)
//                .build();
//
//        WorkSpace createdWorkspace = WorkSpace.create(
//                new WorkSpaceUpsertRequest("facade-workspace", null, List.of())
//        );
//
//        user.addWorkSpace(createdWorkspace);
//        user.selectWorkSpace(createdWorkspace);
//
//        userRepository.saveAndFlush(user);
//        lineEditor.initializeLines(createdWorkspace.getId());
//        return workSpaceRepository.findById(createdWorkspace.getId()).orElseThrow();
//    }
//
//    private record BoundElement(Long id) {
//    }
//}
