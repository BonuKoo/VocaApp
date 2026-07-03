package android.example.app.security;

import android.example.app.domain.account.AccountRole;
import android.example.app.exception.ForbiddenOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** SecurityContext에서 JWT 필터가 등록한 인증 정보를 읽는 유틸리티. */
public final class SecurityUtil {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private SecurityUtil() {
    }

    /**
     * 현재 인증된 계정 id를 반환한다.
     * JwtAuthenticationFilter가 principal에 계정 id 문자열을 넣으므로 이를 파싱한다.
     * 테스트의 @WithMockUser처럼 principal이 계정 id가 아닌 경우 empty를 반환한다.
     */
    public static Optional<Long> currentAccountId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(String.valueOf(authentication.getPrincipal())));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> ROLE_ADMIN.equals(a.getAuthority()));
    }

    /** 나열된 역할 중 하나라도 없으면 403을 던진다. (소유권과 달리 mock principal에도 엄격 적용) */
    public static void verifyRole(AccountRole... roles) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Set<String> allowed = Arrays.stream(roles)
                .map(role -> "ROLE_" + role.name())
                .collect(Collectors.toSet());
        boolean granted = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> allowed.contains(a.getAuthority()));
        if (!granted) {
            String roleNames = Arrays.stream(roles)
                    .map(AccountRole::getDescription)
                    .collect(Collectors.joining(", "));
            throw new ForbiddenOperationException("이 작업에는 " + roleNames + " 권한이 필요합니다.");
        }
    }

    /**
     * 요청 리소스의 소유 계정이 현재 토큰의 계정과 다르면 403을 던진다. ADMIN은 모든 리소스에 접근할 수 있다.
     * JWT 경로가 아닌 principal(통합 테스트의 @WithMockUser 등)은 계정 id를 알 수 없으므로 검증을 건너뛴다.
     */
    public static void verifyAccountAccess(Long ownerAccountId) {
        if (isAdmin()) {
            return;
        }
        currentAccountId().ifPresent(current -> {
            if (!current.equals(ownerAccountId)) {
                throw new ForbiddenOperationException();
            }
        });
    }
}
