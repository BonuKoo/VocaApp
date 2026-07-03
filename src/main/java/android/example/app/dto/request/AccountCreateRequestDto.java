package android.example.app.dto.request;

import android.example.app.domain.account.AccountRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AccountCreateRequestDto {

    @NotBlank @Email
    private String email;
   @NotBlank
    private String password;

//    @NotBlank
    private String name;

    @NotNull
    private AccountRole role;

    @Builder
    public AccountCreateRequestDto(String email, String password, String name, AccountRole role) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = role;
    }
}