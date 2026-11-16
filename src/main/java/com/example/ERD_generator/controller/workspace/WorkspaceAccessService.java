package com.example.ERD_generator.controller.workspace;

import com.example.ERD_generator.user.*;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 워크스페이스 접근 권한을 확인하고 필요하면 선택 상태를 동기화하는 서비스이다.
 * <p>
 * 단순 조회처럼 보이지만 선택되지 않은 워크스페이스를 요청하면 사용자의 선택 상태를 변경하는 부수 효과가 있다.
 */
@Service
@RequiredArgsConstructor
public class WorkspaceAccessService {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;

    /**
     * 사용자가 워크스페이스를 소유하는지 확인하고, 선택 상태가 아니면 선택된 워크스페이스로 변경한다.
     */
    public WorkSpace ensureSelectedWorkspace(Long userId, Long workspaceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        if (!workSpace.isSelected()) {
            user.selectWorkSpace(workSpace);
            userRepository.save(user);
        }
        return workSpace;
    }

    /**
     * 선택 상태 변경 없이 워크스페이스 소유권만 확인한다.
     */
    public WorkSpace ensureWorkspaceOwner(Long userId, Long workspaceId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }
}
