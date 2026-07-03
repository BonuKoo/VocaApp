package android.example.app.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class QuizAttemptRequestDto {

    @NotNull
    private Long accountId;

    @NotEmpty
    @Valid
    private List<AnswerDto> answers;

    @Builder
    public QuizAttemptRequestDto(Long accountId, List<AnswerDto> answers) {
        this.accountId = accountId;
        this.answers = answers;
    }

    @Getter
    @NoArgsConstructor
    public static class AnswerDto {

        @NotNull
        private Long quizQuestionId;

        @NotNull
        private Long selectedVocaItemId;

        @Builder
        public AnswerDto(Long quizQuestionId, Long selectedVocaItemId) {
            this.quizQuestionId = quizQuestionId;
            this.selectedVocaItemId = selectedVocaItemId;
        }
    }
}
