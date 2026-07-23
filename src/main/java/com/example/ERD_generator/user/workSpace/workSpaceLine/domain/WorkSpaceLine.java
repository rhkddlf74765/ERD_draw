package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Comparator;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 에디터의 한 줄을 저장하는 엔티티이다.
 * <p>
 * 각 라인은 고유한 lineId, 표시 내용, 정렬 기준인 {@link SortKey},
 * 그리고 ERD 스키마 요소와의 연결 상태를 가진다.
 * 성능과 결합도 관리를 위해 {@code WorkSpace} 엔티티를 직접 참조하지 않고 workspaceId만 저장한다.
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

    public static final Comparator<WorkSpaceLine> SORT_KEY_ASC =
            Comparator.comparing(WorkSpaceLine::getSortKey);

    public static final Comparator<WorkSpaceLine> SORT_KEY_DESC =
            SORT_KEY_ASC.reversed();

    // DB PK (내부 관계 맺기 및 인덱싱용)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 외부 통신 및 Optimistic UI 매핑 용
    @Column(name = "line_id", nullable = false, length = 64, updatable = false)
    private String lineId;

    /**
     * 라인 조회와 정렬에서 워크스페이스 엔티티 그래프가 함께 로딩되는 것을 피하기 위한 외래키 값이다.
     */
    @Column(name = "workspace_id", nullable = false, updatable = false)
    private Long workSpaceId;

    @Embedded
    private LineContent lineContent;

    @Embedded
    private SortKey sortKey;

    @Embedded
    private LineBinding lineBinding;

    /**
     * 유효한 라인 엔티티를 생성한다.
     *
     * @param workSpaceId 소속 워크스페이스 id
     * @param lineId 클라이언트 동기화에 사용하는 라인 id
     * @param lineContent 라인 내용
     * @param sortKey 정렬 키
     * @param lineBinding 스키마 요소 연결 상태
     */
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

    /**
     * 새 라인 엔티티를 생성한다.
     *
     * @param workSpaceId 소속 워크스페이스 id
     * @param lineContent 라인 내용
     * @param sortKey 정렬 키
     * @return 스키마 요소와 아직 연결되지 않은 라인
     */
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

    /**
     * 내용이 없는 빈 슬롯 라인을 생성한다.
     *
     * @param workSpaceId 소속 워크스페이스 id
     * @param sortKey 정렬 키
     * @return 빈 라인
     */
    public static WorkSpaceLine blank(Long workSpaceId, SortKey sortKey) {
        return create(
                workSpaceId,
                LineContent.of("", 0),
                sortKey
        );
    }

    @PostLoad
    private void restoreEmptyBinding() {
        if (lineBinding == null) {
            lineBinding = LineBinding.empty();
        }
    }

    /**
     * 라인 내용을 새 값 객체로 교체한다.
     *
     * @param newLineContent 새 라인 내용
     */
    @Transactional
    public void updateContent(LineContent newLineContent) {
        if (newLineContent == null) {
            throw new IllegalArgumentException("LineContent is null");
        }

        this.lineContent = newLineContent;
    }

    /**
     * 라인의 정렬 키를 변경한다.
     *
     * @param newSortKey 새 정렬 키
     */
    public void changeSortKey(SortKey newSortKey) {
        if (newSortKey == null) {
            throw new IllegalArgumentException("sortKey is null");
        }

        this.sortKey = newSortKey;
    }

    /**
     * 라인을 스키마 요소 식별 정보에 연결한다.
     *
     * @param schemaElementId 연결할 스키마 요소 id
     * @param elementType 연결할 스키마 요소 타입
     */
    @Transactional
    public void bind(Long schemaElementId, EntryType elementType) {
        this.lineBinding = LineBinding.bind(schemaElementId, elementType);
    }

    /**
     * 라인과 스키마 요소의 연결을 제거한다.
     */
    public void unbind() {
        this.lineBinding = LineBinding.empty();
    }

    /**
     * 라인 내용이 비어 있는지 확인한다.
     *
     * @return 빈 라인 여부
     */
    public boolean isBlank() {
        return lineContent.isBlank();
    }

    /**
     * 스키마 요소와 연결되어 있는지 확인한다.
     *
     * @return 연결 여부
     */
    public boolean isBound() {
        return lineBinding.isBound();
    }

    /**
     * 스키마 요소와 연결되지 않았는지 확인한다.
     *
     * @return 미연결 여부
     */
    public boolean isUnbound() {
        return lineBinding.isUnbound();
    }

    /**
     * 현재 라인 내용과 전달받은 라인 내용이 같은지 비교한다.
     *
     * @param newContent 비교할 라인 내용
     * @return 같은 내용인지 여부
     */
    public boolean hasSameContent(LineContent newContent) {
        return lineContent.equals(newContent);
    }

    /**
     * 라인 문자열을 반환한다.
     *
     * @return 라인 문자열
     */
    public String getContent() {
        return lineContent.getContent();
    }

    /**
     * 라인의 들여쓰기 깊이를 반환한다.
     *
     * @return 들여쓰기 깊이
     */
    public int getIndent() {
        return lineContent.getIndent();
    }

    /**
     * 라인에 연결된 스키마 요소 id를 반환한다.
     *
     * @return 연결된 스키마 요소 id, 없으면 null
     */
    public Long getSchemaElementId() {
        return lineBinding.getSchemaElementId();
    }

    /**
     * 연결된 스키마 요소의 타입을 반환한다.
     *
     * @return 연결이 없으면 {@link EntryType#EMPTY_SLOT}, 있으면 해당 스키마 요소 타입
     */
    public EntryType getElementType() {
        return lineBinding.getElementType();
    }

    public boolean isEmptySlot() {
        return lineBinding.isUnbound();
    }
}
