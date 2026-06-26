package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/**
 * WorkSpace가 가지는 에디터 내 개별 라인의 데이터 표현 객체
 * <p>
 * 각 라인의 고유 식별자, 내용, 정렬 기준이 되는 핵심 키인 {@link SortKey}를 관리한다.
 * <br>
 * 자신이 속한 부모 워크스페이스의 식별자를 논리적 외래키 형태로 보존한다.
 * <br>
 * 정렬 키 변경이나 본문 수정 등 자기 자신에 국한된 상태 변경 행위 수행
 */
@Entity
@Table(
        name = "script_line",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_script_line_line_id", columnNames = "line_id"),
                @UniqueConstraint(name = "uk_script_line_workspace_sort_key", columnNames = {"workspace_id",
                        "sort_key"})
        },
        indexes = {
                @Index(name = "idx_script_line_workspace_sort_key", columnList = "workspace_id, sort_key")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkSpaceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "line_id", nullable = false, length = 64, updatable = false)
    private String lineId;

    /**
     * {@link com.example.ERD_generator.user.workSpace.WorkSpace}를 직접적으로 참조하지 않고 외래키 참조로 설정한다.
     * 라인을 조회하거나 수정할때마다 {@link com.example.ERD_generator.user.workSpace.WorkSpace} 프록시/영속성 그래프가
     * 따라 붙는 문제를 막기 위해서 이와 같이 설정했음
     */
    @Column(name = "workspace_id", nullable = false, updatable = false)
    private Long workSpaceId;

    @Embedded
    private LineContent lineContent;

    @Embedded
    private SortKey sortKey;

    @Embedded
    private LineBinding lineBinding;

    private WorkSpaceLine(
            Long workSpaceId,
            String lineId,
            LineContent lineContent,
            SortKey sortKey,
            LineBinding lineBinding
    ) {
        if (workSpaceId == null) {
            throw new IllegalArgumentException("workspaceId is null");
        }

        if (lineId == null || lineId.isBlank()) {
            throw new IllegalArgumentException("Invalid lineId: " + lineId);
        }

        if (lineContent == null) {
            throw new IllegalArgumentException("lineContent is null");
        }

        if (sortKey == null) {
            throw new IllegalArgumentException("sortKey is null");
        }

        if (lineBinding == null) {
            throw new IllegalArgumentException("lineBinding is null");
        }

        this.workSpaceId = workSpaceId;
        this.lineId = lineId;
        this.lineContent = lineContent;
        this.sortKey = sortKey;
        this.lineBinding = lineBinding;
    }

    public static WorkSpaceLine create(
            Long workSpaceId,
            LineContent lineContent,
            SortKey sortKey
    ) {
        return new WorkSpaceLine(
                workSpaceId,
                UUID.randomUUID().toString(),
                lineContent,
                sortKey,
                LineBinding.empty()
        );
    }

    public static WorkSpaceLine blank(Long workSpaceId, SortKey sortKey) {
        return create(
                workSpaceId,
                LineContent.of("", 0),
                sortKey
        );
    }

    @Transactional
    public void updateContent(LineContent newLineContent) {
        if (newLineContent == null) {
            throw new IllegalArgumentException("LineContent is null");
        }

        this.lineContent = newLineContent;
    }


    public void changeSortKey(SortKey newSortKey) {
        if (newSortKey == null) {
            throw new IllegalArgumentException("sortKey is null");
        }

        this.sortKey = newSortKey;
    }

    @Transactional
    public void bind(SchemaElement schemaElement) {
        this.lineBinding = LineBinding.bind(schemaElement);
    }

    public void unbind() {
        this.lineBinding = LineBinding.empty();
    }

    public boolean isBlank() {
        return lineContent.isBlank();
    }

    public boolean isBound() {
        return lineBinding.isBound();
    }

    public boolean isUnbound() {
        return lineBinding.isUnbound();
    }

    public boolean hasSameContent(LineContent newContent) {
        return lineContent.equals(newContent);
    }

    public String getContent() {
        return lineContent.getContent();
    }

    public int getIndent() {
        return lineContent.getIndent();
    }

    public SchemaElement getSchemaElement() {
        return lineBinding.getSchemaElement();
    }

    public EntryType getElementType() {
        SchemaElement schemaElement = getSchemaElement();
        return schemaElement == null ? EntryType.EMPTY_SLOT : schemaElement.getEntryType();
    }
}
