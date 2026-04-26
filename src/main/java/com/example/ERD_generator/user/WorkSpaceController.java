package com.example.ERD_generator.user;

import java.util.List;

import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
public class WorkSpaceController {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public List<WorkSpaceResponse> list(@AuthenticationPrincipal UserDetails userDetails) {
        return workSpaceRepository.findAllByOwnerIdOrderByUpdatedAtDesc(userDetails.getId()).stream()
                .map(WorkSpaceResponse::from)
                .toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<WorkSpaceResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));

        WorkSpace workSpace = WorkSpace.builder()
                .name(isBlank(request.name()) ? "새 Workspace" : request.name().trim())
                .dslContent(defaultDsl(request.dslContent()))
                .relationalModelContent(request.relationalModelContent())
                .sqlContent(request.sqlContent())
                .displayMode(defaultDisplayMode(request.displayMode()))
                .realtimeEnabled(request.realtimeEnabled() == null || request.realtimeEnabled())
                .build();

        user.addWorkSpace(workSpace);
        userRepository.save(user);
        return ResponseEntity.ok(WorkSpaceResponse.from(workSpace));
    }

    @PutMapping("/{workspaceId}")
    @Transactional
    public ResponseEntity<WorkSpaceResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workspaceId,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        if (!isBlank(request.name())) {
            workSpace.setName(request.name().trim());
        }
        if (request.dslContent() != null) {
            workSpace.setDslContent(request.dslContent());
        }
        if (request.relationalModelContent() != null) {
            workSpace.setRelationalModelContent(request.relationalModelContent());
        }
        if (request.sqlContent() != null) {
            workSpace.setSqlContent(request.sqlContent());
        }
        if (request.displayMode() != null) {
            workSpace.setDisplayMode(request.displayMode());
        }
        if (request.realtimeEnabled() != null) {
            workSpace.setRealtimeEnabled(request.realtimeEnabled());
        }

        return ResponseEntity.ok(WorkSpaceResponse.from(workSpace));
    }

    @PostMapping("/{workspaceId}/select")
    @Transactional
    public ResponseEntity<WorkSpaceResponse> select(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workspaceId
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.selectWorkSpace(workSpace);
        userRepository.save(user);
        return ResponseEntity.ok(WorkSpaceResponse.from(workSpace));
    }

    @DeleteMapping("/{workspaceId}")
    @Transactional
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workspaceId
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.removeWorkSpace(workSpace);
        userRepository.save(user);
        return ResponseEntity.noContent().build();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private DisplayMode defaultDisplayMode(DisplayMode displayMode) {
        return DisplayMode.DUAL_MODEL;
    }

    private String defaultDsl(String dslContent) {
        return dslContent == null ? "[{\"lineNumber\":0,\"content\":\"\",\"indent\":0}]" : dslContent;
    }

    public record WorkSpaceUpsertRequest(
            String name,
            String dslContent,
            String relationalModelContent,
            String sqlContent,
            DisplayMode displayMode,
            Boolean realtimeEnabled
    ) {
    }

    public record WorkSpaceResponse(
            Long id,
            String name,
            String dslContent,
            String relationalModelContent,
            String sqlContent,
            boolean selected,
            DisplayMode displayMode,
            boolean realtimeEnabled,
            String createdAt,
            String updatedAt
    ) {
        static WorkSpaceResponse from(WorkSpace workSpace) {
            return new WorkSpaceResponse(
                    workSpace.getId(),
                    workSpace.getName(),
                    workSpace.getDslContent(),
                    workSpace.getRelationalModelContent(),
                    workSpace.getSqlContent(),
                    workSpace.isSelected(),
                    workSpace.getDisplayMode(),
                    workSpace.isRealtimeEnabled(),
                    workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                    workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString()
            );
        }
    }
}
