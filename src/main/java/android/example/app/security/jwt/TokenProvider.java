package android.example.app.security.jwt;

import android.example.app.domain.account.Account;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/** JWT 토큰을 생성하고 검증한다. subject에 계정 id, role 클레임에 계정 역할을 담는다. */
@Component
public class TokenProvider {

    public static final String CLAIM_ROLE = "role";

    private final SecretKey signingKey;
    private final JwtParser jwtParser;
    private final long expiryHours;

    public TokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiry-hours}") long expiryHours
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        // 파서는 스레드 세이프하므로 한 번만 만들어 재사용한다 (요청마다 생성 방지)
        this.jwtParser = Jwts.parser().verifyWith(signingKey).build();
        this.expiryHours = expiryHours;
    }

    public String create(Account account) {
        Date expiryDate = Date.from(Instant.now().plus(expiryHours, ChronoUnit.HOURS));
        return Jwts.builder()
                .subject(String.valueOf(account.getId()))
                .claim(CLAIM_ROLE, account.getRole().name())
                .issuer("voca-app")
                .issuedAt(new Date())
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    /** 서명/만료를 검증하고 클레임을 반환한다. 유효하지 않으면 JwtException이 발생한다. */
    public Claims validateAndGetClaims(String token) {
        return jwtParser.parseSignedClaims(token).getPayload();
    }
}
