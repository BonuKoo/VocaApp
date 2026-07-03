package android.example.app.domain.quiz;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.item.VocaItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "quiz_question", uniqueConstraints = {
        @UniqueConstraint(name = "uk_quiz_question_order", columnNames = {"quiz_id", "question_order"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizQuestion extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    // 정답 단어. 문제는 이 단어의 뜻을 고르는 형식이다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_item_id", nullable = false)
    private VocaItem vocaItem;

    @Column(name = "question_order", nullable = false)
    private int questionOrder;

    // 보기로 노출할 VocaItem id들을 표시 순서 그대로 CSV로 저장한다(정답 포함).
    // 생성 시점에 확정해 저장하므로, 이후 단어가 수정/추가돼도 채점 기준이 흔들리지 않는다.
    @Column(nullable = false, length = 200)
    private String choiceItemIds;

    @Builder
    private QuizQuestion(Quiz quiz, VocaItem vocaItem, int questionOrder, List<Long> choiceIds) {
        this.quiz = quiz;
        this.vocaItem = vocaItem;
        this.questionOrder = questionOrder;
        this.choiceItemIds = choiceIds.stream().map(String::valueOf)
                .reduce((a, b) -> a + "," + b).orElseThrow();
    }

    public List<Long> getChoiceIds() {
        return Arrays.stream(choiceItemIds.split(",")).map(Long::valueOf).toList();
    }

    public boolean isCorrect(Long selectedVocaItemId) {
        return vocaItem.getId().equals(selectedVocaItemId);
    }
}
