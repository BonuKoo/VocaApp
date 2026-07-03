package android.example.app.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class StudyReviewRequestDto {

    @NotNull
    private Long accountId;

    @NotNull
    private Long vocaItemId;

    @NotNull
    private Boolean correct;

    @Builder
    public StudyReviewRequestDto(Long accountId, Long vocaItemId, Boolean correct) {
        this.accountId = accountId;
        this.vocaItemId = vocaItemId;
        this.correct = correct;
    }
}
