package android.example.app.domain.account;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AccountRole {
    STUDENT("학생"),
    TEACHER("선생님"),
    ADMIN("관리자");

    private final String description;
}