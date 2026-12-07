package com.example.ERD_generator.support;

import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import jakarta.persistence.EntityManager;
import java.util.UUID;

/**
 * 통합 테스트에서 스키마·관계형 모델 행이 속할 실제 작업 공간을 만든다.
 * 테이블의 workspace_id가 workspaces를 가리키는 외래 키를 갖게 되면, 없는 id(예: 1L)로 넣은 행은 저장되지 않는다.
 */
public final class TestWorkspaces {

    /**
     * 유틸리티 클래스라 인스턴스를 만들지 않는다.
     */
    private TestWorkspaces() {
    }

    /**
     * 새 사용자와 그 사용자의 작업 공간을 저장하고 작업 공간 id를 돌려준다.
     * 호출한 테스트의 트랜잭션 안에서 저장되므로, 테스트가 롤백되면 함께 사라진다.
     * 이메일은 매번 달라 여러 번 불러도 겹치지 않는다.
     *
     * @param em 테스트가 쓰는 EntityManager
     * @return 저장된 작업 공간 id
     */
    public static Long create(EntityManager em) {
        User user = User.builder()
                .email("test-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("test-user")
                .role(Role.USER)
                .build();
        WorkSpace workspace = WorkSpace.create(new WorkspaceCreateRequest("test-workspace", SqlDialect.POSTGRESQL));
        user.addWorkSpace(workspace);
        em.persist(user);
        em.flush();
        return workspace.getId();
    }
}
