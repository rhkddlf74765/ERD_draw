package com.example.ERD_generator.controller.workspace;

import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.WorkSpace;
import com.example.ERD_generator.user.WorkSpaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkspaceAccessService {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;

    public void ensureSelectedWorkspace(UserDetails userDetails, Long workspaceId) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        if (!workSpace.isSelected()) {
            user.selectWorkSpace(workSpace);
            userRepository.save(user);
        }
    }
}
