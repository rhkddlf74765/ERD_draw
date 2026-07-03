package com.example.ERD_generator.visualizer;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.RelationalDiagramService;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class RelationalDiagramServiceIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private RelationalDiagramService relationalDiagramService;

    @Autowired
    private SchemaTableRepository schemaTableRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("FK가 다른 테이블의 PK를 참조하면 relational diagram에 컬럼 단위 edge를 생성한다")
    void buildAndStore_createsFkPkEdgesBetweenColumns() {
        WorkSpace workspace = createWorkspace();
        Long workspaceId = workspace.getId();

        SchemaTable userTable = new SchemaTable("User", workspaceId);
        SchemaColumn userId = new SchemaColumn("id", anyType());
        userTable.addColumn(userId);
        PrimaryKeyGroup userPk = new PrimaryKeyGroup("PK_User");
        userTable.setPrimaryKeyGroup(userPk);
        userPk.addColumn(userId);
        entityManager.persist(userTable);
        entityManager.flush();

        SchemaTable postTable = new SchemaTable("Post", workspaceId);
        SchemaColumn postId = new SchemaColumn("post_id", anyType());
        SchemaColumn postUserId = new SchemaColumn("user_id", anyType());
        postTable.addColumn(postId);
        postTable.addColumn(postUserId);
        PrimaryKeyGroup postPk = new PrimaryKeyGroup("PK_Post");
        postTable.setPrimaryKeyGroup(postPk);
        postPk.addColumn(postId);

        ForeignKeyColumnGroup postUserFk = new ForeignKeyColumnGroup("FK_Post_User", userTable);
        postTable.addForeignKeyColumnGroup(postUserFk);
        postUserFk.addColumnPair(postUserId, userId);
        entityManager.persist(postTable);
        entityManager.flush();
        entityManager.clear();

        List<SchemaTable> tables = schemaTableRepository.findAllByWorkspaceId(workspaceId).stream()
                .sorted(Comparator.comparing(SchemaTable::getTableName))
                .toList();

        DiagramData diagramData = relationalDiagramService.buildAndStore(workspaceId, tables);

        assertThat(diagramData.getNodes()).hasSize(2);
        assertThat(diagramData.getEdges()).hasSize(1);

        DiagramEdge edge = diagramData.getEdges().get(0);
        assertThat(edge.getFrom()).isEqualTo("table-" + postTable.getId());
        assertThat(edge.getTo()).isEqualTo("table-" + userTable.getId());
        assertThat(edge.getFromField()).isEqualTo("user_id");
        assertThat(edge.getToField()).isEqualTo("id");
        assertThat(edge.getType()).isEqualTo("FOREIGN_KEY_REFERENCE");

        DiagramData storedDiagram = relationalDiagramService.readStoredDiagram(workspaceId);
        assertThat(storedDiagram.getEdges()).hasSize(1);
        assertThat(storedDiagram.getEdges().get(0).getFromField()).isEqualTo("user_id");
        assertThat(storedDiagram.getEdges().get(0).getToField()).isEqualTo("id");
    }

    private WorkSpace createWorkspace() {
        User user = User.builder()
                .email("relational-diagram-edge@example.com")
                .password("password")
                .name("diagram-edge-user")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(new com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest("relational-edge-workspace", null, java.util.List.of()));

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);
        userRepository.saveAndFlush(user);
        return workspace;
    }

    private static AttributeType anyType() {
        return AttributeType.values()[0];
    }
}
