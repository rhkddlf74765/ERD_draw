package com.example.ERD_generator.auth;

import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CrossSiteRequestFilter crossSiteRequestFilter;
    private final SecurityErrorHandler securityErrorHandler;
    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * CSRF 토큰을 쿠키({@code XSRF-TOKEN})에 저장하는 저장소를 만든다.
     * JS가 읽어 헤더로 보내야 하므로 HttpOnly를 끈다. 토큰은 인증 정보가 아니어서 읽혀도 계정을 쓸 수 없다.
     *
     * @param secure HTTPS 요청에만 쿠키를 보낼지 여부. 인증 쿠키와 같은 설정을 쓴다
     * @return 쿠키 기반 CSRF 토큰 저장소
     */
    @Bean
    public CsrfTokenRepository csrfTokenRepository(@Value("${app.auth.cookie-secure:true}") boolean secure) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax"));
        return repository;
    }

    /**
     * 요청 인증과 보안 헤더 규칙을 구성한다. 서버 세션 없이 요청마다 Access 토큰으로만 인증한다.
     * 인증이 쿠키로 이루어지므로 쓰기 요청은 CSRF 토큰을 확인하고, {@link CrossSiteRequestFilter}가
     * 다른 출처의 쓰기 요청을 한 번 더 막으며, CSP로 허용되지 않은 스크립트와 외부 전송을 차단한다.
     * HSTS는 전송 계층 정책이라 TLS를 처리하는 nginx가 맡고, 앱은 붙이지 않는다.
     *
     * @param http                Spring Security 설정 빌더
     * @param csrfTokenRepository CSRF 토큰 쿠키 저장소
     * @return 구성된 보안 필터 체인
     * @throws Exception 보안 설정 구성에 실패한 경우
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository)
            throws Exception {
        return http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(configurer -> configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(authorize -> authorize
                        // 에러 디스패치에는 JWT 필터가 돌지 않는다. 막으면 쓰기 요청의 401, 405가 /login redirect로 바뀐다
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/login", "/signup", "/api/auth/signup").permitAll()
                        // 문서와 의견 보내기 화면은 가입 전에 읽을 수 있어야 한다. 정적인 설명만 있다. 없는 페이지는 컨트롤러가 404로 답한다
                        .requestMatchers(HttpMethod.GET, "/docs", "/docs/*", "/docs/images/**", "/feedback").permitAll()
                        // 의견은 가입 전에도 보낼 수 있어야 한다. CSRF 토큰과 다른 출처 차단은 그대로 적용된다
                        .requestMatchers(HttpMethod.POST, "/api/feedback").permitAll()
                        // Access 토큰이 만료된 상태에서도 재발급과 로그아웃을 할 수 있어야 한다
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh", "/api/auth/logout").permitAll()
                        // 데이터 없는 화면 HTML. Access가 만료돼도 JS가 실행되어 재발급할 수 있어야 한다
                        .requestMatchers(HttpMethod.GET, "/workspace/select", "/index").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/public/**", "/dist/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler))
                // HSTS는 TLS를 처리하는 nginx가 붙인다(deploy/nginx). 앱은 HTTPS 여부를 프록시 헤더로 추측할 뿐이고,
                // 앱이 죽었을 때 nginx가 내는 502에는 앱이 붙일 수 없다. CSP처럼 앱 내용에 따라 정해지는 헤더만 앱이 맡는다
                .headers(headers -> headers
                        .httpStrictTransportSecurity(hsts -> hsts.disable())
                        .contentSecurityPolicy(csp -> csp.policyDirectives(ContentSecurityPolicy.headerValue())))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(crossSiteRequestFilter, JwtAuthenticationFilter.class)
                .build();
    }
}
