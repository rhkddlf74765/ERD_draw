package com.example.ERD_generator.user;

import com.example.ERD_generator.diagram.ErdDiagram;
import com.example.ERD_generator.diagram.RelationalDiagram;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Access(AccessType.FIELD)
@Table(name = "workspaces")
public class WorkSpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean selected;

    @Enumerated(EnumType.STRING)
    @Column(name = "sql_dialect", nullable = false, length = 20)
    private SqlDialectType sqlDialect = SqlDialectType.MYSQL;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @OneToMany(mappedBy = "workSpace", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<WorkSpaceLine> lines = new ArrayList<>();

    @OneToOne(mappedBy = "workspace", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ErdDiagram erdDiagram;

    @OneToOne(mappedBy = "workspace", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private RelationalDiagram relationalDiagram;

    @Builder
    public WorkSpace(String name, boolean selected) {
        this.name = name;
        this.selected = selected;
        this.sqlDialect = SqlDialectType.MYSQL;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void initializeDiagrams() {
        if (erdDiagram == null) {
            ErdDiagram diagram = new ErdDiagram();
            diagram.setWorkspace(this);
            erdDiagram = diagram;
        }

        if (relationalDiagram == null) {
            RelationalDiagram diagram = new RelationalDiagram();
            diagram.setWorkspace(this);
            relationalDiagram = diagram;
        }
    }

    public void replaceLines(List<WorkSpaceLine> nextLines) {
        if (nextLines == null || nextLines.isEmpty()) {
            lines.clear();
            return;
        }

        List<WorkSpaceLine> normalizedNextLines = nextLines.stream()
                .sorted(Comparator.comparingInt(WorkSpaceLine::getLineNumber))
                .toList();

        lines.sort(Comparator.comparingInt(WorkSpaceLine::getLineNumber));

        int sharedCount = Math.min(lines.size(), normalizedNextLines.size());
        for (int index = 0; index < sharedCount; index++) {
            WorkSpaceLine existing = lines.get(index);
            WorkSpaceLine incoming = normalizedNextLines.get(index);
            existing.setLineNumber(incoming.getLineNumber());
            existing.setContent(incoming.getContent());
            existing.setIndent(incoming.getIndent());
        }

        while (lines.size() > normalizedNextLines.size()) {
            lines.remove(lines.size() - 1);
        }

        for (int index = sharedCount; index < normalizedNextLines.size(); index++) {
            WorkSpaceLine incoming = normalizedNextLines.get(index);
            addLine(new WorkSpaceLine(incoming.getLineNumber(), incoming.getContent(), incoming.getIndent()));
        }
        lines.sort(Comparator.comparingInt(WorkSpaceLine::getLineNumber));
    }

    public void addLine(WorkSpaceLine line) {
        if (line == null) {
            return;
        }
        line.setWorkSpace(this);
        lines.add(line);
    }

}
