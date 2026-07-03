package android.example.app.domain.book;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BookType {
    DEFAULT("시스템 기본 제공 단어장"),
    CUSTOM("사용자 생성 단어장");

    private final String description;

}