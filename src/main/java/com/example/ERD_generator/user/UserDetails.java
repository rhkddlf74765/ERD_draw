package com.example.ERD_generator.user;

import java.util.Collection;
import java.util.List;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@Getter
public class UserDetails implements org.springframework.security.core.userdetails.UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final String name;
    private final Role role;

    public UserDetails(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.name = user.getName();
        this.role = user.getRole();
    }

    /**
     * 토큰 값만으로 인증 주체를 만든다.
     *
     * @param id   사용자 ID
     * @param role 사용자 역할
     */
    private UserDetails(Long id, Role role) {
        this.id = id;
        this.email = null;
        this.password = null;
        this.name = null;
        this.role = role;
    }

    /**
     * 검증된 Access 토큰으로 인증 주체를 만든다. DB를 조회하지 않으므로 이메일, 이름, 비밀번호는 없다.
     * 사용자 정보가 필요한 곳은 ID로 DB에서 다시 읽어야 한다.
     *
     * @param id   사용자 ID
     * @param role 사용자 역할
     * @return ID와 역할만 가진 인증 주체
     */
    public static UserDetails fromClaims(Long id, Role role) {
        return new UserDetails(id, role);
    }

    public String getDisplayName() {
        return name;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.getAuthority()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    /**
     * Spring Security가 쓰는 사용자 식별자를 돌려준다.
     * 토큰으로 만든 주체에는 이메일이 없으므로 null 대신 사용자 ID를 돌려준다.
     *
     * @return 이메일, 없으면 사용자 ID 문자열
     */
    @Override
    public String getUsername() {
        if (email == null) {
            return String.valueOf(id);
        }
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
