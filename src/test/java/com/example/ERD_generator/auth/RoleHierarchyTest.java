package com.example.ERD_generator.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@UnitTest
@DisplayName("역할 계층")
class RoleHierarchyTest {

    private final RoleHierarchy roleHierarchy = new SecurityConfig(null, null, null, null).roleHierarchy();

    /**
     * 한 역할이 계층을 따라 가질 수 있는 모든 권한을 구한다.
     *
     * @param authority 시작 권한 (예: ROLE_ADMIN)
     * @return 물려받은 권한까지 포함한 권한 이름 목록
     */
    private List<String> reachable(String authority) {
        Collection<? extends GrantedAuthority> authorities =
                roleHierarchy.getReachableGrantedAuthorities(List.of(new SimpleGrantedAuthority(authority)));
        return authorities.stream().map(GrantedAuthority::getAuthority).toList();
    }

    @Test
    @DisplayName("관리자는 회원 권한을 물려받는다")
    void adminReachesUser() {
        // when
        List<String> authorities = reachable("ROLE_ADMIN");

        // then
        assertThat(authorities).contains("ROLE_USER");
    }

    @Test
    @DisplayName("매니저는 회원 권한을 물려받는다")
    void managerReachesUser() {
        // when
        List<String> authorities = reachable("ROLE_MANAGER");

        // then
        assertThat(authorities).contains("ROLE_USER");
    }

    @Test
    @DisplayName("계층에 없는 역할은 회원 권한을 얻지 못한다")
    void unknownRoleDoesNotReachUser() {
        // when
        List<String> authorities = reachable("ROLE_GUEST");

        // then
        assertThat(authorities).containsExactly("ROLE_GUEST");
    }

    @Test
    @DisplayName("회원은 매니저와 관리자 권한을 얻지 못한다")
    void userDoesNotReachUpperRoles() {
        // when
        List<String> authorities = reachable("ROLE_USER");

        // then
        assertThat(authorities).containsExactly("ROLE_USER");
    }

    @Test
    @DisplayName("매니저는 관리자 권한을 얻지 못한다")
    void managerDoesNotReachAdmin() {
        // when
        List<String> authorities = reachable("ROLE_MANAGER");

        // then
        assertThat(authorities).doesNotContain("ROLE_ADMIN");
    }
}
