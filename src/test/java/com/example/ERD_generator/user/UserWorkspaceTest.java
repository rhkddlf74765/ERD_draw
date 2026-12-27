package com.example.ERD_generator.user;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("사용자의 워크스페이스 목록")
class UserWorkspaceTest {

    @Test
    @DisplayName("워크스페이스를 추가하면 목록에 들어가고 그 사용자가 주인이 된다")
    void addWorkSpace_setsOwner() {
        // given
        User user = user();
        WorkSpace workSpace = workspace("Workspace A");

        // when
        user.addWorkSpace(workSpace);

        // then
        assertThat(user.getWorkSpaces()).containsExactly(workSpace);
        assertThat(workSpace.getOwner()).isSameAs(user);
    }

    @Test
    @DisplayName("워크스페이스를 빼면 목록에서 사라지고 주인이 없어진다")
    void removeWorkSpace_clearsOwner() {
        // given
        User user = user();
        WorkSpace first = workspace("Workspace A");
        WorkSpace second = workspace("Workspace B");
        user.addWorkSpace(first);
        user.addWorkSpace(second);

        // when
        user.removeWorkSpace(first);

        // then
        assertThat(user.getWorkSpaces()).containsExactly(second);
        assertThat(first.getOwner()).isNull();
    }

    /**
     * 워크스페이스가 없는 사용자를 만든다.
     *
     * @return 새 사용자
     */
    private User user() {
        return User.builder()
                .email("tester@example.com")
                .password("encoded-password")
                .name("tester")
                .role(Role.USER)
                .build();
    }

    /**
     * 이름만 정한 빈 워크스페이스를 만든다.
     *
     * @param name 워크스페이스 이름
     * @return 새 워크스페이스
     */
    private WorkSpace workspace(String name) {
        return WorkSpace.create(new WorkSpaceUpsertRequest(name, null, List.of()));
    }
}
