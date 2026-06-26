package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramSaveRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkSpaceService {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final WorkSpaceLineRepository workSpaceLineRepository;
    private final WorkSpaceLineEditor workSpaceLineEditor;

    /**
     * 사용자의 워크스페이스 리스트 반환
     * @param userId
     * @return
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceSummaryResponse> listWorkspaces(Long userId) {
        return workSpaceRepository.findWorkspaceSummariesByOwnerIdOrderByUpdatedAtDesc(userId);
    }

    /**
     * 새로운 워크 스페이스 생성
     * @param userId
     * @param request
     * @return
     */
    @Transactional
    public WorkSpaceResponse createWorkspace(Long userId, WorkSpaceUpsertRequest request) {
        User user = getRequiredUser(userId);

        WorkSpace workSpace = WorkSpace.create(isBlank(request.name()) ? "New Workspace" : request.name().trim());
        workSpace.setSqlDialect(request.sqlDialect() == null ? SqlDialectType.MYSQL : request.sqlDialect());

        user.addWorkSpace(workSpace);
        workSpaceRepository.save(workSpace);
        workSpaceLineEditor.initializeLines(workSpace.getId());
        return WorkSpaceResponse.full(workSpace, getLineMappings(workSpace.getId()));
    }

    /**
     * 워크스페이스 수정
     * 워크스페이스는 이름과 {@link SqlDialectType}를 수정 가능하다.
     * @param userId
     * @param workspaceId
     * @param request
     * @return
     */
    @Transactional
    public WorkSpaceResponse updateWorkspace(Long userId, Long workspaceId, WorkSpaceUpsertRequest request) {
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        if (!isBlank(request.name())) {
            workSpace.setName(request.name().trim());
        }
        if (request.sqlDialect() != null) {
            workSpace.setSqlDialect(request.sqlDialect());
        }

        return WorkSpaceResponse.full(workSpace, getLineMappings(workspaceId));
    }

    /**
     * 워크스페이스를 선택한다.
     * 워크스페이스가 가지고 있는 요소들을 반환한다.
     * @param userId
     * @param workspaceId
     * @return
     */
    @Transactional
    public WorkSpaceResponse selectWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = workSpaceRepository.findSelectionViewByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.selectWorkSpace(workSpace);
        userRepository.save(user);
        return WorkSpaceResponse.selection(workSpace);
    }

    /**
     * 워크스페이스 삭제
     * @param userId
     * @param workspaceId
     */
    @Transactional
    public void deleteWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        user.removeWorkSpace(workSpace);
        userRepository.save(user);
    }

    /**
     * 워크스페이스의 다이어그램을 저장한다.
     * @param userId
     * @param workspaceId
     * @param request
     * @return
     */
    @Transactional
    public DiagramResponse saveDiagram(Long userId, Long workspaceId, DiagramSaveRequest request) {
        getRequiredWorkspace(workspaceId, userId);

        /*
            다이어그램 타입은 ERD일 수도 있고 Relational model일 수도 있다.
            두 가지 타입에 대해 save를 지원한다.
         */
        throw new UnsupportedOperationException("Use dedicated diagram service for diagram commands.");
    }

    @Transactional(readOnly = true)
    public WorkSpace getWorkSpace(Long workspaceId) {
        return workSpaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
    }

    @Transactional(readOnly = true)
    public List<LineMappingSnapshot> getLineMappings(Long workspaceId) {
        return toLineMappings(workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId));
    }

    @Transactional(readOnly = true)
    public List<LineStateResponse> getLineStates(Long workspaceId) {
        return toLineStates(workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId));
    }

    @Transactional(readOnly = true)
    public List<LineStateResponse> getLineStatesByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }
        java.util.Set<Long> targetIds = new java.util.LinkedHashSet<>(elementIds);
        return toLineStatesFiltered(
                workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId),
                line -> line.getSchemaElement() != null && targetIds.contains(line.getSchemaElement().getId())
        );
    }

    @Transactional(readOnly = true)
    public List<LineMappingSnapshot> getLineMappingsByElementIds(Long workspaceId, Collection<Long> elementIds) {
        if (elementIds == null || elementIds.isEmpty()) {
            return List.of();
        }
        java.util.Set<Long> targetIds = new java.util.LinkedHashSet<>(elementIds);
        return toLineMappingsFiltered(
                workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId),
                line -> line.getSchemaElement() != null && targetIds.contains(line.getSchemaElement().getId())
        );
    }

    @Transactional(readOnly = true)
    public List<LineStateResponse> getLineStatesByLineIds(Long workspaceId, Collection<String> lineIds) {
        if (lineIds == null || lineIds.isEmpty()) {
            return List.of();
        }
        java.util.Set<String> targetIds = new java.util.LinkedHashSet<>(lineIds);
        return toLineStatesFiltered(
                workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId),
                line -> targetIds.contains(line.getLineId())
        );
    }

    @Transactional(readOnly = true)
    public List<LineMappingSnapshot> getLineMappingsByLineIds(Long workspaceId, Collection<String> lineIds) {
        if (lineIds == null || lineIds.isEmpty()) {
            return List.of();
        }
        java.util.Set<String> targetIds = new java.util.LinkedHashSet<>(lineIds);
        return toLineMappingsFiltered(
                workSpaceLineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId),
                line -> targetIds.contains(line.getLineId())
        );
    }

    private List<LineStateResponse> toLineStatesFiltered(List<WorkSpaceLine> lines, java.util.function.Predicate<WorkSpaceLine> filter) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        List<LineStateResponse> responses = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            WorkSpaceLine line = lines.get(index);
            if (!filter.test(line)) {
                continue;
            }
            responses.add(new LineStateResponse(
                    line.getLineId(),
                    index,
                    line.getSortKey().getValue(),
                    line.getContent() == null ? "" : line.getContent(),
                    line.getIndent()
            ));
        }
        return List.copyOf(responses);
    }

    private List<LineMappingSnapshot> toLineMappingsFiltered(List<WorkSpaceLine> lines, java.util.function.Predicate<WorkSpaceLine> filter) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        List<LineMappingSnapshot> responses = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            WorkSpaceLine line = lines.get(index);
            if (!filter.test(line)) {
                continue;
            }
            responses.add(new LineMappingSnapshot(
                    line.getLineId(),
                    index,
                    line.getSortKey().getValue(),
                    line.getSchemaElement() == null ? null : line.getSchemaElement().getId(),
                    line.getElementType()
            ));
        }
        return List.copyOf(responses);
    }

    private List<LineStateResponse> toLineStates(List<WorkSpaceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        List<LineStateResponse> responses = new ArrayList<>(lines.size());
        for (int index = 0; index < lines.size(); index++) {
            WorkSpaceLine line = lines.get(index);
            responses.add(new LineStateResponse(
                    line.getLineId(),
                    index,
                    line.getSortKey().getValue(),
                    line.getContent() == null ? "" : line.getContent(),
                    line.getIndent()
            ));
        }
        return List.copyOf(responses);
    }

    private List<LineMappingSnapshot> toLineMappings(List<WorkSpaceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        List<LineMappingSnapshot> responses = new ArrayList<>(lines.size());
        for (int index = 0; index < lines.size(); index++) {
            WorkSpaceLine line = lines.get(index);
            responses.add(new LineMappingSnapshot(
                    line.getLineId(),
                    index,
                    line.getSortKey().getValue(),
                    line.getSchemaElement() == null ? null : line.getSchemaElement().getId(),
                    line.getElementType()
            ));
        }
        return List.copyOf(responses);
    }

    private User getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
    }

    private WorkSpace getRequiredWorkspace(Long workspaceId, Long userId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
