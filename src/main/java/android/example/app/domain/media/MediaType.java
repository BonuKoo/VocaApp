package android.example.app.domain.media;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MediaType {
    VIDEO("영상"),
    AUDIO("오디오"),
    IMAGE("이미지");

    private final String description;
}
