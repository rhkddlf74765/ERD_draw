package com.example.ERD_generator.user;

import com.example.ERD_generator.user.workSpace.WorkSpace;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter
@NoArgsConstructor
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkSpace> workSpaces = new ArrayList<>();

    @Builder
    public User(String email, String password, String name, Role role) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = role == null ? Role.USER : role;
    }

    /**
     * 작업 공간을 이 사용자의 것으로 추가한다.
     *
     * @param workSpace 추가할 작업 공간
     */
    public void addWorkSpace(WorkSpace workSpace) {
        workSpaces.add(workSpace);
        workSpace.setOwner(this);
    }

    /**
     * 작업 공간을 이 사용자의 목록에서 뺀다. 목록에서 빠진 작업 공간은 orphanRemoval로 삭제된다.
     *
     * @param workSpace 뺄 작업 공간
     */
    public void removeWorkSpace(WorkSpace workSpace) {
        workSpaces.remove(workSpace);
        workSpace.setOwner(null);
    }
}
