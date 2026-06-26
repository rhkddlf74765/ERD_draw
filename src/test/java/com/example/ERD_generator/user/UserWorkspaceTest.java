package com.example.ERD_generator.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.user.workSpace.WorkSpace;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
        WorkSpace workSpace = new WorkSpace("Workspace A", false);

        user.addWorkSpace(workSpace);

        assertThat(user.getWorkSpaces()).containsExactly(workSpace);
        assertThat(user.getSelectedWorkSpace()).isNull();
        assertThat(workSpace.isSelected()).isFalse();
        assertThat(workSpace.getOwner()).isSameAs(user);
        assertThat(workSpace.getErdDiagram()).isNotNull();
        assertThat(workSpace.getRelationalDiagram()).isNotNull();
        assertThat(workSpace.getErdDiagram().getWorkspace()).isSameAs(workSpace);
        assertThat(workSpace.getRelationalDiagram().getWorkspace()).isSameAs(workSpace);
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
        WorkSpace first = new WorkSpace("Workspace A", false);
        WorkSpace second = new WorkSpace("Workspace B", false);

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
        WorkSpace foreignWorkspace = new WorkSpace("Workspace A", false);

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
        WorkSpace first = new WorkSpace("Workspace A", false);
        WorkSpace second = new WorkSpace("Workspace B", false);

        user.addWorkSpace(first);
        user.addWorkSpace(second);
        user.selectWorkSpace(first);

        user.removeWorkSpace(first);

        assertThat(user.getWorkSpaces()).containsExactly(second);
        assertThat(user.getSelectedWorkSpace()).isSameAs(second);
        assertThat(second.isSelected()).isTrue();
        assertThat(first.getOwner()).isNull();
    }
}
