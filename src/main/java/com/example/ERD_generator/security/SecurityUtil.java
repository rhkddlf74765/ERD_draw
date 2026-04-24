package com.example.ERD_generator.security;

import com.example.ERD_generator.user.UserDetails;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    public static Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof UserDetails userDetails) {
            return userDetails.getId();
        }

        throw new RuntimeException("로그인 정보가 없습니다.");
    }
}
