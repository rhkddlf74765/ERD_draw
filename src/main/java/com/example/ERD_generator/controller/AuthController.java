package com.example.ERD_generator.controller;

import com.example.ERD_generator.auth.AuthService;
import com.example.ERD_generator.auth.CustomUserDetailsService;
import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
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

    private static final String AUTH_COOKIE_NAME = "AUTH_TOKEN";

    private final AuthService authService;
    private final CustomUserDetailsService userDetailsService;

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
            attachToken(response, payload.token());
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
        AuthPayload payload = authService.signup(request);
        return ResponseEntity.ok(payload.response());
    }

    @PostMapping("/api/auth/logout")
    @ResponseBody
    @Operation(summary = "Logout", description = "Clears the authentication cookie and invalidates the current session.")
    @SecurityRequirement(name = "auth-token-cookie")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        Cookie cookie = new Cookie(AUTH_COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/auth/me")
    @ResponseBody
    @Operation(summary = "Current user", description = "Returns the currently authenticated user.")
    @SecurityRequirement(name = "auth-token-cookie")
    public ResponseEntity<AuthResponse> me(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(authService.me(userDetails));
    }

    private void attachToken(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie(AUTH_COOKIE_NAME, token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setSecure(false);
        cookie.setMaxAge((int) Duration.ofDays(1).getSeconds());
        response.addCookie(cookie);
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
