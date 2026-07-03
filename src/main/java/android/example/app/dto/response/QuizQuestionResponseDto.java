package android.example.app.dto.response;

import android.example.app.domain.item.VocaItem;
import android.example.app.domain.quiz.QuizQuestion;
import android.example.app.domain.quiz.QuizType;
import lombok.Getter;

import java.util.List;
import java.util.Map;

/**
 * 문제 응답. 정답(vocaItemId)은 노출하지 않는다.
 * - MEANING_CHOICE: 단어(questionText)를 보고 뜻(choices[].text)을 고른다.
 * - WORD_CHOICE: 뜻(questionText)을 보고 단어(choices[].text)를 고른다.
 * word/choices[].meaning 필드는 기존 클라이언트 호환용으로 MEANING_CHOICE에서만 채워진다.
 */
@Getter
public class QuizQuestionResponseDto {
    private final Long id;
    private final int questionOrder;
    private final String questionText;
    private final String word;
    private final List<ChoiceDto> choices;

    public QuizQuestionResponseDto(QuizQuestion question, Map<Long, VocaItem> choiceItemMap, QuizType quizType) {
        this.id = question.getId();
        this.questionOrder = question.getQuestionOrder();
        boolean meaningChoice = quizType == QuizType.MEANING_CHOICE;
        // WORD_CHOICE에서 단어를 노출하면 보기에서 정답이 드러나므로 뜻만 내려준다.
        this.questionText = meaningChoice ? question.getVocaItem().getWord() : question.getVocaItem().getMeaning();
        this.word = meaningChoice ? question.getVocaItem().getWord() : null;
        this.choices = question.getChoiceIds().stream()
                .map(choiceItemMap::get)
                .map(item -> new ChoiceDto(item, meaningChoice))
                .toList();
    }

    @Getter
    public static class ChoiceDto {
        private final Long vocaItemId;
        private final String text;
        private final String meaning;

        public ChoiceDto(VocaItem vocaItem, boolean meaningChoice) {
            this.vocaItemId = vocaItem.getId();
            this.text = meaningChoice ? vocaItem.getMeaning() : vocaItem.getWord();
            this.meaning = meaningChoice ? vocaItem.getMeaning() : null;
        }
    }
}
