package android.example.app.security.jwt;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Authorization: Bearer 헤더의 JWT를 검증해 SecurityContext에 인증 정보를 등록한다.
 * 토큰이 없거나 유효하지 않으면 인증 없이 다음 필터로 넘기고,
 * 보호된 경로 접근은 시큐리티 체인의 EntryPoint가 401로 응답한다.
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenProvider tokenProvider;

    // CORS 사전 요청(OPTIONS)은 인증 대상이 아니다
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        return request.getMethod().equals("OPTIONS");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String token = parseBearerToken(request);
            if (token != null) {
                Claims claims = tokenProvider.validateAndGetClaims(token);
                String accountId = claims.getSubject();
                String role = claims.get(TokenProvider.CLAIM_ROLE, String.class);

                AbstractAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        accountId, null,
                        role != null
                                ? AuthorityUtils.createAuthorityList("ROLE_" + role)
                                : AuthorityUtils.NO_AUTHORITIES);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
                securityContext.setAuthentication(authentication);
                SecurityContextHolder.setContext(securityContext);
            }
        } catch (Exception ex) {
            // 만료/위조 토큰은 미인증 상태로 통과시켜 EntryPoint가 401 처리하게 한다
            log.debug("JWT 검증 실패: {}", ex.getMessage());
        }
        filterChain.doFilter(request, response);
    }

    private String parseBearerToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
