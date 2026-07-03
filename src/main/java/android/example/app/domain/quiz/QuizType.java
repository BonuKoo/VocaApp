package android.example.app.domain.quiz;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QuizType {
    MEANING_CHOICE("뜻 고르기 (4지선다)"),
    WORD_CHOICE("단어 고르기 (4지선다)");

    private final String description;
}
