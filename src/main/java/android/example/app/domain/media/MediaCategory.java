package android.example.app.domain.media;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MediaCategory {
    PRONUNCIATION("발음"),
    EXAMPLE_SENTENCE("예문 활용");

    private final String description;
}
