package com.example.ERD_generator.security;

import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtil {

    private static WorkSpaceRepository workSpaceRepository;

    public SecurityUtil(WorkSpaceRepository workSpaceRepository) {
        SecurityUtil.workSpaceRepository = workSpaceRepository;
    }

    /**
     * 로그인한 사용자의 id를 돌려준다.
     *
     * @return 로그인한 사용자 id
     * @throws RuntimeException 인증 정보에 사용자 정보가 없는 경우
     */
    public static Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof UserDetails userDetails) {
            return userDetails.getId();
        }

        throw new RuntimeException("No login information.");
    }

    /**
     * 로그인한 사용자가 지금 선택한 작업 공간의 id를 돌려준다.
     *
     * @return 선택된 작업 공간 id
     * @throws RuntimeException 로그인 정보가 없거나 선택된 작업 공간이 없는 경우
     */
    public static Long getCurrentWorkspaceId() {
        Long userId = getCurrentUserId();

        return workSpaceRepository.findByOwnerIdAndSelectedTrue(userId)
                .map(WorkSpace::getId)
                .orElseThrow(() -> new RuntimeException("No workspace is selected."));
    }
}
