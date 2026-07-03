package android.example.app.dto.request;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 이름/비밀번호 변경 요청. null 또는 빈 값인 필드는 변경하지 않는다. */
@Getter
@NoArgsConstructor
public class AccountUpdateRequestDto {

    private String name;

    private String password;

    @Builder
    public AccountUpdateRequestDto(String name, String password) {
        this.name = name;
        this.password = password;
    }
}
