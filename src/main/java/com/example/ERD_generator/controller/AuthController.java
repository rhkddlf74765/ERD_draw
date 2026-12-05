package com.example.ERD_generator.controller;

import com.example.ERD_generator.auth.AuthCookieManager;
import com.example.ERD_generator.auth.AuthService;
import com.example.ERD_generator.auth.AuthStoreUnavailableException;
import com.example.ERD_generator.auth.LoginRateLimitedException;
import com.example.ERD_generator.auth.ReturnPath;
import com.example.ERD_generator.auth.SecurityErrorCode;
import com.example.ERD_generator.auth.SecurityErrorHandler;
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
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and session bootstrap APIs.")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieManager authCookieManager;
    private final CsrfTokenRepository csrfTokenRepository;
    private final SecurityErrorHandler securityErrorHandler;

    /**
     * 로그인 화면을 보여 준다. 이미 로그인했으면 돌아갈 경로로 바로 보낸다.
     * 돌아갈 경로는 로그인 폼이 숨은 입력으로 다시 보내, 로그인 뒤 그 화면으로 돌아가게 한다.
     * 어떤 화면인지는 알지 않고, 같은 사이트 경로인지만 {@link ReturnPath}로 확인한다.
     *
     * @param userDetails 로그인한 사용자. 로그인하지 않았으면 null
     * @param returnTo    로그인 뒤 돌아갈 경로. 없거나 받을 수 없는 값이면 기본 경로
     * @param model       돌아갈 경로를 화면에 넘길 모델
     * @return 로그인 뷰, 또는 돌아갈 경로로의 redirect
     */
    @GetMapping("/login")
    @Hidden
    public String loginPage(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String returnTo,
            Model model
    ) {
        ReturnPath returnPath = ReturnPath.of(returnTo);
        if (userDetails != null) {
            return "redirect:" + returnPath.value();
        }
        model.addAttribute("returnTo", returnPath.value());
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

    /**
     * DSL 문법 문서 화면을 돌려준다.
     * 처음 온 사람이 가입 전에 문법을 읽어 볼 수 있도록 로그인 없이 연다. 정적인 설명만 담고 사용자 데이터는 넣지 않는다.
     *
     * @return 뷰 이름
     */
    @GetMapping("/docs")
    @Hidden
    public String docsPage() {
        return "docs";
    }

    /**
     * 워크스페이스 선택 화면의 HTML을 돌려준다.
     * Access 토큰이 만료돼도 화면의 JS가 재발급할 수 있도록 공개하므로, 이 템플릿에 사용자 데이터를 넣으면 안 된다.
     *
     * @return 뷰 이름
     */
    @GetMapping("/workspace/select")
    @Hidden
    public String workspaceSelectionPage() {
        return "workspace-select";
    }

    /**
     * 편집기 화면의 HTML을 돌려준다.
     * Access 토큰이 만료돼도 화면의 JS가 재발급할 수 있도록 공개하므로, 이 템플릿에 사용자 데이터를 넣으면 안 된다.
     *
     * @return 뷰 이름
     */
    @GetMapping("/index")
    @Hidden
    public String indexPage() {
        return "index";
    }

    /**
     * 폼 로그인을 처리하고 Access와 Refresh 쿠키를 발급한다.
     * Refresh 쿠키는 {@code /api/auth} 경로로만 전송되어 여기서는 이전 세션을 알 수 없다.
     * 로그아웃 없이 다시 로그인하면 이전 세션은 쓰이지 않다가 TTL로 사라진다.
     *
     * 실패 메시지는 서버 세션 없이 표시하도록 고정 문구를 쓰는 {@code ?error} 파라미터로 전달한다.
     * 연속 실패가 한도에 도달하면 redirect 대신 429와 {@code Retry-After}로 로그인 화면을 바로 보여 준다.
     * 인증 저장소에 접근하지 못하면 503으로 로그인 화면을 보여 준다. 비밀번호 오류처럼 보이면 사용자가 계속 다시 입력하기 때문이다.
     * 성공하면 CSRF 토큰을 교체해, 로그인 전에 심어 둔 토큰을 로그인 후에 쓸 수 없게 한다.
     * 실패·제한·장애는 이메일 원문 없이 계정 해시 앞 8자리와 함께 로그에 남긴다(무차별 대입 확인용).
     *
     * 성공하면 돌아갈 경로로 보내고, 실패·제한·장애로 로그인 화면을 다시 보일 때도 그 경로를 이어 간다.
     *
     * @param email    이메일
     * @param password 비밀번호
     * @param returnTo 로그인 뒤 돌아갈 경로. 없거나 받을 수 없는 값이면 기본 경로
     * @param request  CSRF 토큰을 만들 요청
     * @param response 쿠키와 제한 응답 헤더를 담을 응답
     * @param model    제한 시 남은 시간이나 장애 안내, 돌아갈 경로를 화면에 넘길 모델
     * @return 성공하면 돌아갈 경로, 실패하면 로그인 페이지로의 redirect, 제한되거나 장애면 로그인 뷰
     */
    @PostMapping("/login")
    @Hidden
    public String handleLogin(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(required = false) String returnTo,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model
    ) {
        ReturnPath returnPath = ReturnPath.of(returnTo);
        try {
            AuthPayload payload = authService.login(new AuthRequest(email, password));
            authCookieManager.issue(response, payload.accessToken(), payload.refreshToken());
            rotateCsrfToken(request, response);
            return "redirect:" + returnPath.value();
        } catch (LoginRateLimitedException exception) {
            securityErrorHandler.recordLoginFailure(
                    SecurityErrorCode.LOGIN_RATE_LIMITED, HttpStatus.TOO_MANY_REQUESTS.value(), request, email);
            long retryAfterSeconds = toWholeSeconds(exception.retryAfter());
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
            model.addAttribute("retryAfterMinutes", Math.ceilDiv(retryAfterSeconds, 60));
            model.addAttribute("returnTo", returnPath.value());
            return "login";
        } catch (AuthStoreUnavailableException exception) {
            securityErrorHandler.recordLoginFailure(
                    SecurityErrorCode.AUTH_STORE_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE.value(), request, email);
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            model.addAttribute("authUnavailable", true);
            model.addAttribute("returnTo", returnPath.value());
            return "login";
        } catch (IllegalArgumentException exception) {
            securityErrorHandler.recordLoginFailure(
                    SecurityErrorCode.LOGIN_FAILED, HttpStatus.FOUND.value(), request, email);
            if (returnPath.isDefault()) {
                return "redirect:/login?error";
            }
            return "redirect:/login?error&returnTo=" + returnPath.encoded();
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
     * 제출된 토큰이 거부되면(재사용, 폐기, 위조) 로그에 남긴다. 쿠키가 없는 경우는 로그인 전 확인에서 늘 생기므로 남기지 않는다.
     *
     * @param request  Refresh 쿠키를 읽을 요청
     * @param response 쿠키를 담을 응답
     * 인증 저장소에 접근하지 못하면 공통 예외 처리에서 503으로 응답하고 쿠키를 건드리지 않는다.
     *
     * @return 재발급하면 204, 동시 요청이면 409, 토큰이 유효하지 않으면 401
     */
    @PostMapping("/api/auth/refresh")
    @ResponseBody
    @Operation(summary = "Refresh tokens", description = "Rotates the refresh token cookie and issues a new access token cookie.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tokens refreshed"),
            @ApiResponse(responseCode = "401", description = "Refresh token is invalid, expired, or reused"),
            @ApiResponse(responseCode = "409", description = "Another request has just refreshed the tokens"),
            @ApiResponse(responseCode = "503", description = "Session store is temporarily unavailable. Cookies are kept")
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
            securityErrorHandler.record(SecurityErrorCode.REFRESH_REJECTED, HttpStatus.UNAUTHORIZED.value(), request);
            authCookieManager.expire(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        authCookieManager.issue(response, result.accessToken(), result.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * 이 기기만 로그아웃한다. 세션을 폐기하고 쿠키를 삭제하며 다른 기기는 유지된다.
     * CSRF 토큰도 교체해, 같은 브라우저의 다음 로그인과 토큰을 공유하지 않게 한다.
     * Access 토큰이 이미 만료된 상태에서도 호출할 수 있다.
     * 세션을 폐기하지 못하면 503으로 응답하고 쿠키를 지우지 않는다. 쿠키만 지우면 화면은 로그아웃되지만
     * 서버의 세션은 살아 있어, 복사된 Refresh 토큰을 계속 쓸 수 있기 때문이다. 사용자는 다시 시도할 수 있다.
     *
     * @param request  Refresh 쿠키를 읽을 요청
     * @param response 쿠키 삭제를 담을 응답
     * @return 204. 세션 저장소 장애면 공통 예외 처리가 503으로 응답한다
     */
    @PostMapping("/api/auth/logout")
    @ResponseBody
    @Operation(summary = "Logout", description = "Revokes this device's session and clears the authentication cookies.")
    @SecurityRequirement(name = "auth-token-cookie")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authCookieManager.readRefreshToken(request).ifPresent(authService::logout);
        authCookieManager.expire(response);
        rotateCsrfToken(request, response);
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
     * 새 CSRF 토큰을 만들어 쿠키에 저장한다. 응답의 마지막 쿠키가 적용되므로 이전 토큰을 덮어쓴다.
     *
     * @param request  토큰을 만들 요청
     * @param response 쿠키를 담을 응답
     */
    private void rotateCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(request), request, response);
    }

    /**
     * 남은 시간을 초 단위로 올림한다. 내림하면 안내한 시각에 다시 시도해도 아직 막혀 있을 수 있다.
     *
     * @param duration 남은 시간
     * @return 초 단위로 올림한 값
     */
    private long toWholeSeconds(Duration duration) {
        return Math.ceilDiv(duration.toMillis(), 1000);
    }
}
