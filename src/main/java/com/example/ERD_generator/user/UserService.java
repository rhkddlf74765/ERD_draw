package com.example.ERD_generator.user;


import com.example.ERD_generator.user.workSpace.WorkSpace;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User verifyUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new RuntimeException("user not found"));
    }

    @Transactional
    public void addWorkSpace(User user, WorkSpace workSpace) {
        user.addWorkSpace(workSpace);
    }
}
