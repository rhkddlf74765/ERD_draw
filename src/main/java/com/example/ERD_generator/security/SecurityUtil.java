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

    public static Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof UserDetails userDetails) {
            return userDetails.getId();
        }

        throw new RuntimeException("로그인 정보가 없습니다.");
    }

    public static Long getCurrentWorkspaceId() {
        Long userId = getCurrentUserId();

        return workSpaceRepository.findByOwnerIdAndSelectedTrue(userId)
                .map(WorkSpace::getId)
                .orElseThrow(() -> new RuntimeException("현재 선택된 workspace가 없습니다."));
    }
}
