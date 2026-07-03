package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.diagram.domain.RelationalDiagram;
import java.time.LocalDateTime;

/**
 * 워크스페이스에 저장된 다이어그램 메타데이터와 화면 데이터를 담는 응답 DTO이다.
 *
 * @param id 다이어그램 id
 * @param workspaceId 워크스페이스 id
 * @param version 다이어그램 버전
 * @param createdAt 생성 시각 문자열
 * @param updatedAt 수정 시각 문자열
 * @param diagramData 노드/엣지 데이터
 */
public record DiagramResponse(
        Long id,
        Long workspaceId,
        Long version,
        String createdAt,
        String updatedAt,
        DiagramDataResponse diagramData
) {
    /**
     * ERD 다이어그램 엔티티를 응답 DTO로 변환한다.
     *
     * @param diagram ERD 다이어그램 엔티티
     * @return 다이어그램 응답
     */
    public static DiagramResponse from(ErdDiagram diagram) {
        return fromWorkspaceDiagram(
                diagram == null ? null : diagram.getId(),
                diagram == null ? null : diagram.getWorkspaceId(),
                diagram == null ? null : diagram.getVersion(),
                diagram == null ? null : diagram.getCreatedAt(),
                diagram == null ? null : diagram.getUpdatedAt(),
                diagram == null ? null : diagram.getDiagramData()
        );
    }

    /**
     * 관계형 다이어그램 엔티티를 응답 DTO로 변환한다.
     *
     * @param diagram 관계형 다이어그램 엔티티
     * @return 다이어그램 응답
     */
    public static DiagramResponse from(RelationalDiagram diagram) {
        return fromWorkspaceDiagram(
                diagram == null ? null : diagram.getId(),
                diagram == null ? null : diagram.getWorkspaceId(),
                diagram == null ? null : diagram.getVersion(),
                diagram == null ? null : diagram.getCreatedAt(),
                diagram == null ? null : diagram.getUpdatedAt(),
                diagram == null ? null : diagram.getDiagramData()
        );
    }

    /**
     * 공통 다이어그램 필드를 응답 DTO로 변환한다.
     *
     * @param id 다이어그램 id
     * @param workspaceId 워크스페이스 id
     * @param version 다이어그램 버전
     * @param createdAt 생성 시각
     * @param updatedAt 수정 시각
     * @param diagramData 다이어그램 화면 데이터
     * @return 다이어그램 응답, 모든 값이 null이면 null
     */
    private static DiagramResponse fromWorkspaceDiagram(
            Long id,
            Long workspaceId,
            Long version,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            DiagramData diagramData
    ) {
        if (id == null && workspaceId == null && version == null && createdAt == null && updatedAt == null && diagramData == null) {
            return null;
        }

        return new DiagramResponse(
                id,
                workspaceId,
                version,
                createdAt == null ? null : createdAt.toString(),
                updatedAt == null ? null : updatedAt.toString(),
                DiagramDataResponse.from(diagramData)
        );
    }
}
