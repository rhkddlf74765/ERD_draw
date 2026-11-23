package com.example.ERD_generator.controller;

import com.example.ERD_generator.auth.AuthCookieManager;
import com.example.ERD_generator.auth.AuthService;
import com.example.ERD_generator.auth.CustomUserDetailsService;
import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.auth.dto.TokenRefreshResult;
import com.example.ERD_generator.auth.session.RefreshToken;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Controller
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and session bootstrap APIs.")
public class AuthController {

    private final AuthService authService;
    private final CustomUserDetailsService userDetailsService;
    private final AuthCookieManager authCookieManager;

    @GetMapping("/login")
    @Hidden
    public String loginPage(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails != null) {
            return "redirect:/workspace/select";
        }
        return "login";
    }

    @GetMapping("/signup")
    @Hidden
    public String signupPage() {
        return "signup";
    }

    @GetMapping("/")
    @Hidden
    public String rootPage(@AuthenticationPrincipal UserDetails userDetails) {
        return "landing";
    }

    @GetMapping("/workspace/select")
    @Hidden
    public String workspaceSelectionPage(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        return "workspace-select";
    }

    @GetMapping("/index")
    @Hidden
    public String indexPage(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        return "index";
    }

    /**
     * 폼 로그인을 처리하고 Access와 Refresh 쿠키를 발급한다.
     * Refresh 쿠키는 {@code /api/auth} 경로로만 전송되어 여기서는 이전 세션을 알 수 없다.
     * 로그아웃 없이 다시 로그인하면 이전 세션은 쓰이지 않다가 TTL로 사라진다.
     *
     * @param email              이메일
     * @param password           비밀번호
     * @param request            요청
     * @param response           쿠키를 담을 응답
     * @param redirectAttributes 실패 메시지를 전달할 속성
     * @return 성공하면 워크스페이스 선택, 실패하면 로그인 페이지로의 redirect
     */
    @PostMapping("/login")
    @Hidden
    public String handleLogin(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes
    ) {
        try {
            AuthPayload payload = authService.login(new AuthRequest(email, password));
            authCookieManager.issue(response, payload.accessToken(), payload.refreshToken());
            persistAuthenticatedUser(request, email);
            return "redirect:/workspace/select";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("loginError", exception.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/api/auth/signup")
    @ResponseBody
    @Operation(summary = "Sign up", description = "Creates a new user account and returns authenticated user information.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Signup completed"),
            @ApiResponse(responseCode = "400", description = "Invalid signup request", content = @Content(schema = @Schema(implementation = com.example.ERD_generator.exception.GlobalExceptionHandler.SimpleMessageResponse.class)))
    })
    public ResponseEntity<AuthResponse> signup(@RequestBody SignupRequest request) {
        return ResponseEntity.ok(authService.signup(request));
    }

    /**
     * Refresh 쿠키로 토큰을 재발급한다.
     * 다른 요청이 방금 재발급한 경우(409)에는 그 요청이 받은 새 쿠키를 지우지 않도록 쿠키를 건드리지 않는다.
     *
     * @param request  Refresh 쿠키를 읽을 요청
     * @param response 쿠키를 담을 응답
     * @return 재발급하면 204, 동시 요청이면 409, 토큰이 유효하지 않으면 401
     */
    @PostMapping("/api/auth/refresh")
    @ResponseBody
    @Operation(summary = "Refresh tokens", description = "Rotates the refresh token cookie and issues a new access token cookie.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tokens refreshed"),
            @ApiResponse(responseCode = "401", description = "Refresh token is invalid, expired, or reused"),
            @ApiResponse(responseCode = "409", description = "Another request has just refreshed the tokens")
    })
    public ResponseEntity<Void> refresh(HttpServletRequest request, HttpServletResponse response) {
        Optional<RefreshToken> presented = authCookieManager.readRefreshToken(request);
        if (presented.isEmpty()) {
            authCookieManager.expire(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        TokenRefreshResult result = authService.refresh(presented.get());
        if (result.status() == TokenRefreshResult.Status.IN_PROGRESS) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        if (result.status() == TokenRefreshResult.Status.REJECTED) {
            authCookieManager.expire(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        authCookieManager.issue(response, result.accessToken(), result.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * 이 기기만 로그아웃한다. 세션을 폐기하고 쿠키를 삭제하며 다른 기기는 유지된다.
     * Access 토큰이 이미 만료된 상태에서도 호출할 수 있다.
     *
     * @param request  Refresh 쿠키를 읽을 요청
     * @param response 쿠키 삭제를 담을 응답
     * @return 204
     */
    @PostMapping("/api/auth/logout")
    @ResponseBody
    @Operation(summary = "Logout", description = "Revokes this device's session and clears the authentication cookies.")
    @SecurityRequirement(name = "auth-token-cookie")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authCookieManager.readRefreshToken(request).ifPresent(authService::logout);
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        authCookieManager.expire(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/auth/me")
    @ResponseBody
    @Operation(summary = "Current user", description = "Returns the currently authenticated user.")
    @SecurityRequirement(name = "auth-token-cookie")
    public ResponseEntity<AuthResponse> me(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(authService.me(userDetails));
    }

    /**
     * 로그인 성공 직후 Security Context를 직접 만들어 세션에 저장한다.
     * @param request
     * @param email
     */
    private void persistAuthenticatedUser(HttpServletRequest request, String email) {
        UserDetails userDetails = userDetailsService.loadUserByUsername(email.trim());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }
}
