package com.example.ERD_generator.user;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Access(AccessType.FIELD)
@Table(
        name = "workspace_lines",
        uniqueConstraints = @UniqueConstraint(name = "uk_workspace_line_number", columnNames = {"workspace_id", "line_number"})
)
public class WorkSpaceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private WorkSpace workSpace;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "indent_level", nullable = false)
    private int indent;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schema_element_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    @NotFound(action = NotFoundAction.IGNORE)
    private SchemaElement schemaElement;

    @Enumerated(EnumType.STRING)
    @Column(name = "element_type", length = 30)
    private EntryType elementType;

    public WorkSpaceLine(int lineNumber, String content, int indent) {
        this.lineNumber = lineNumber;
        this.content = content;
        this.indent = indent;
        this.elementType = EntryType.EMPTY_SLOT;
    }

    public boolean hasSchemaElement() {
        return schemaElement != null;
    }
}
