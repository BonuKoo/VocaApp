package android.example.app.dto.response;

import android.example.app.domain.item.VocaItem;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class VocaItemResponseDto {
    private final Long id;
    private final String word;
    private final String meaning;
    private final String partOfSpeech;
    // VocaItemResponseDto - 필드 추가분만 표기
    private final String partOfSpeechDescription;
    private final LocalDateTime updatedAt;


    public VocaItemResponseDto(VocaItem vocaItem) {
        this.id = vocaItem.getId();
        this.word = vocaItem.getWord();
        this.meaning = vocaItem.getMeaning();
        this.partOfSpeech = vocaItem.getPartOfSpeech().name();
        this.partOfSpeechDescription = vocaItem.getPartOfSpeech().getDescription();
        this.updatedAt = vocaItem.getUpdatedAt();
    }
}
