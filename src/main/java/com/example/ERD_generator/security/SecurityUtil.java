package com.example.ERD_generator.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

public class SecurityUtil {
    public static Long getCurrentUserId() {
        // SecurityContextHoler에서 인증 정보를 꺼냄
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (principal instanceof UserDetails){
            // userId가 문자열 형태로 들어있으므로 Long으로 변환
            return Long.parseLong(((UserDetails) principal).getUsername());
        }

        throw new RuntimeException("로그인 정보가 없습니다.");
    }
}
