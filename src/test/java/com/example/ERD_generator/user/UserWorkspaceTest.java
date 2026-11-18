package com.example.ERD_generator.user;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("사용자의 워크스페이스 선택")
class UserWorkspaceTest {

    @Test
    @DisplayName("adding first workspace does not select it automatically")
    void addWorkSpace_firstWorkspace_doesNotSelectIt() {
        User user = User.builder()
                .email("tester@example.com")
                .password("encoded-password")
                .name("tester")
                .role(Role.USER)
                .build();
        WorkSpace workSpace = workspace("Workspace A");

        user.addWorkSpace(workSpace);

        assertThat(user.getWorkSpaces()).containsExactly(workSpace);
        assertThat(user.getSelectedWorkSpace()).isNull();
        assertThat(workSpace.isSelected()).isFalse();
        assertThat(workSpace.getOwner()).isSameAs(user);
    }

    @Test
    @DisplayName("selecting another workspace clears previous selection")
    void selectWorkSpace_switchesSelection() {
        User user = User.builder()
                .email("tester@example.com")
                .password("encoded-password")
                .name("tester")
                .role(Role.USER)
                .build();
        WorkSpace first = workspace("Workspace A");
        WorkSpace second = workspace("Workspace B");

        user.addWorkSpace(first);
        user.addWorkSpace(second);

        user.selectWorkSpace(second);

        assertThat(user.getSelectedWorkSpace()).isSameAs(second);
        assertThat(first.isSelected()).isFalse();
        assertThat(second.isSelected()).isTrue();
    }

    @Test
    @DisplayName("selecting a workspace owned by another user throws")
    void selectWorkSpace_notOwned_throws() {
        User owner = User.builder()
                .email("owner@example.com")
                .password("encoded-password")
                .name("owner")
                .role(Role.USER)
                .build();
        User stranger = User.builder()
                .email("stranger@example.com")
                .password("encoded-password")
                .name("stranger")
                .role(Role.USER)
                .build();
        WorkSpace foreignWorkspace = workspace("Workspace A");

        owner.addWorkSpace(foreignWorkspace);

        assertThatThrownBy(() -> stranger.selectWorkSpace(foreignWorkspace))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("workspace does not belong");
    }

    @Test
    @DisplayName("removing selected workspace falls back to next workspace")
    void removeWorkSpace_selectedWorkspace_fallsBackToNext() {
        User user = User.builder()
                .email("tester@example.com")
                .password("encoded-password")
                .name("tester")
                .role(Role.USER)
                .build();
        WorkSpace first = workspace("Workspace A");
        WorkSpace second = workspace("Workspace B");

        user.addWorkSpace(first);
        user.addWorkSpace(second);
        user.selectWorkSpace(first);

        user.removeWorkSpace(first);

        assertThat(user.getWorkSpaces()).containsExactly(second);
        assertThat(user.getSelectedWorkSpace()).isSameAs(second);
        assertThat(second.isSelected()).isTrue();
        assertThat(first.getOwner()).isNull();
    }

    private WorkSpace workspace(String name) {
        return WorkSpace.create(new WorkSpaceUpsertRequest(name, null, List.of()));
    }
}
