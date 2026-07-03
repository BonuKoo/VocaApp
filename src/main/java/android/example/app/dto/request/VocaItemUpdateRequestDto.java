package android.example.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class VocaItemUpdateRequestDto {

    @NotBlank
    private String meaning;
    // word는 uk 제약 + 여러 단어장 공유 데이터이므로 불변 처리(수정 대상 제외)

    @Builder
    public VocaItemUpdateRequestDto(String meaning) {
        this.meaning = meaning;
    }

}
