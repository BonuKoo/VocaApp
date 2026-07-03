package android.example.app.dto.request;

import android.example.app.domain.item.PartOfSpeech;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class VocaItemCreateRequestDto {

    @NotBlank
    private String word;

    @NotBlank
    private String meaning;

    @NotNull
    private PartOfSpeech partOfSpeech;

    @Builder
    public VocaItemCreateRequestDto(String word, String meaning, PartOfSpeech partOfSpeech) {
        this.word = word;
        this.meaning = meaning;
        this.partOfSpeech = partOfSpeech;
    }

}
