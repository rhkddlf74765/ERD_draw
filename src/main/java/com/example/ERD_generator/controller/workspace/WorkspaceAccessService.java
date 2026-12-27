package com.example.ERD_generator.controller.workspace;

import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 워크스페이스 접근 권한을 확인하는 서비스이다.
 */
@Service
@RequiredArgsConstructor
public class WorkspaceAccessService {

    private final WorkSpaceRepository workSpaceRepository;

    /**
     * 사용자가 워크스페이스를 소유하는지 확인한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 확인할 워크스페이스 id
     * @return 소유권이 확인된 워크스페이스
     * @throws IllegalArgumentException 워크스페이스가 없거나 다른 사용자의 것인 경우
     */
    public WorkSpace ensureWorkspaceOwner(Long userId, Long workspaceId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }
}
