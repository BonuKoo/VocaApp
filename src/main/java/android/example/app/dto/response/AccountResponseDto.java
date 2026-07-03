package android.example.app.dto.response;

import android.example.app.domain.account.Account;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class AccountResponseDto {
    private final Long id;
    private final String email;
    private final String name;
    private final String role;
    private final String roleDescription;
    private final LocalDateTime updatedAt;

    public AccountResponseDto(Account account) {
        this.id = account.getId();
        this.email = account.getEmail();
        this.name = account.getName();
        this.role = account.getRole().name();
        this.roleDescription = account.getRole().getDescription();
        this.updatedAt = account.getUpdatedAt();
    }
}
