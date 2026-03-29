package com.example.ERD_generator.applicationLayer;


import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * userID와 LineNumber에 대응되는 객체의 ID를 저장한다.
 */
@Entity
@Table(name = "query_line_mapping",
            uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_line",
                        columnNames = {"user_id", "line_number"}
                )
            })
@Getter
@NoArgsConstructor
public class LineMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Column(name = "element_id", nullable = false)
    private Long elementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "element_type", nullable = false)
    private EntryType elementType;

    public LineMapping(Long userId, int lineNumber, Long elementId, EntryType elementType) {
        this.userId = userId;
        this.lineNumber = lineNumber;
        this.elementId = elementId;
        this.elementType = elementType;
    }

}
