package com.example.ERD_generator.user;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_workspace_id")
    private WorkSpace selectedWorkSpace;

    @Builder
    public User(String email, String password, String name, Role role) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = role == null ? Role.USER : role;
    }

    public void addWorkSpace(WorkSpace workSpace) {
        workSpaces.add(workSpace);
        workSpace.setOwner(this);
        workSpace.initializeDiagrams();
        if (selectedWorkSpace == null) {
            selectedWorkSpace = workSpace;
            workSpace.setSelected(true);
        }
    }

    public void removeWorkSpace(WorkSpace workSpace) {
        workSpaces.remove(workSpace);
        workSpace.setOwner(null);

        if (selectedWorkSpace != null && selectedWorkSpace.equals(workSpace)) {
            selectedWorkSpace = workSpaces.isEmpty() ? null : workSpaces.get(0);
            if (selectedWorkSpace != null) {
                selectedWorkSpace.setSelected(true);
            }
        }
    }

    public void selectWorkSpace(WorkSpace workSpace) {
        if (workSpace == null || workSpace.getOwner() == null || !workSpace.getOwner().equals(this)) {
            throw new IllegalArgumentException("workspace does not belong to this user");
        }

        if (selectedWorkSpace != null) {
            selectedWorkSpace.setSelected(false);
        }
        selectedWorkSpace = workSpace;
        workSpace.setSelected(true);
    }
}
