package android.example.app.dto.response;

import android.example.app.domain.account.Account;
import lombok.Getter;

@Getter
public class LoginResponseDto {
    private final String token;
    private final String refreshToken;
    private final Long accountId;
    private final String email;
    private final String name;
    private final String role;

    public LoginResponseDto(Account account, String token, String refreshToken) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.accountId = account.getId();
        this.email = account.getEmail();
        this.name = account.getName();
        this.role = account.getRole().name();
    }
}
