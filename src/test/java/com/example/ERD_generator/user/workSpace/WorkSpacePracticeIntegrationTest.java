package com.example.ERD_generator.user.workSpace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실습 작업 공간 표시(V4)가 DB에 저장되고, 사용자당 하나만 허용되는지 검증한다.
 */
@Transactional
@DisplayName("실습 작업 공간 저장 (DB 연동)")
class WorkSpacePracticeIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager em;

    @Test
    @DisplayName("실습 표시를 저장하고 다시 읽을 수 있다")
    void practiceFlagIsStored() {
        // given
        User user = newUser();
        WorkSpace practice = WorkSpace.createPractice("Tutorial - Practice");
        user.addWorkSpace(practice);
        em.persist(user);
        em.flush();
        em.clear();

        // when
        WorkSpace reloaded = em.find(WorkSpace.class, practice.getId());

        // then
        assertThat(reloaded.isPractice()).isTrue();
    }

    @Test
    @DisplayName("같은 사용자의 두 번째 실습 작업 공간은 저장되지 않는다")
    void secondPracticeWorkspaceIsRejected() {
        // given
        User user = newUser();
        user.addWorkSpace(WorkSpace.createPractice("Tutorial - Practice"));
        em.persist(user);
        em.flush();
        user.addWorkSpace(WorkSpace.createPractice("Tutorial - Practice"));

        // when & then
        assertThatThrownBy(em::flush).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("실습 작업 공간을 남기면 같은 사용자가 새 실습 작업 공간을 가질 수 있다")
    void keptWorkspaceFreesPracticeSlot() {
        // given
        User user = newUser();
        WorkSpace first = WorkSpace.createPractice("Tutorial - Practice");
        user.addWorkSpace(first);
        em.persist(user);
        em.flush();
        first.keepAsWorkspace("Library");
        // Hibernate는 한 번의 flush에서 INSERT를 UPDATE보다 먼저 보내므로, 남기기를 먼저 반영한다
        em.flush();
        WorkSpace second = WorkSpace.createPractice("Tutorial - Practice");
        user.addWorkSpace(second);

        // when
        em.flush();

        // then
        assertThat(second.getId()).isNotNull();
    }

    /**
     * 이메일이 겹치지 않는 새 사용자를 만든다.
     *
     * @return 저장 전 사용자
     */
    private User newUser() {
        return User.builder()
                .email("practice-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("practice-test")
                .role(Role.USER)
                .build();
    }
}
