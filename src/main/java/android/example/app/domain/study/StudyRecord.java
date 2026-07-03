package android.example.app.domain.study;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.account.Account;
import android.example.app.domain.item.VocaItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "study_record", uniqueConstraints = {
        @UniqueConstraint(name = "uk_study_record_account_item", columnNames = {"account_id", "voca_item_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRecord extends BaseTimeEntity {

    // Leitner 방식 간격 반복: 단계가 오를수록 복습 주기가 길어지고, 오답이면 0단계로 되돌아간다.
    private static final int[] REVIEW_INTERVAL_DAYS = {1, 3, 7, 14, 30};
    private static final int MAX_STAGE = REVIEW_INTERVAL_DAYS.length - 1;

    public static int maxStage() {
        return MAX_STAGE;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_item_id", nullable = false)
    private VocaItem vocaItem;

    @Column(nullable = false)
    private int srsStage;

    @Column(nullable = false)
    private int correctCount;

    @Column(nullable = false)
    private int wrongCount;

    @Column(nullable = false)
    private LocalDateTime lastStudiedAt;

    @Column(nullable = false)
    private LocalDateTime nextReviewAt;

    @Builder
    private StudyRecord(Account account, VocaItem vocaItem) {
        this.account = account;
        this.vocaItem = vocaItem;
        this.srsStage = 0;
        this.correctCount = 0;
        this.wrongCount = 0;
        this.lastStudiedAt = LocalDateTime.now();
        this.nextReviewAt = lastStudiedAt.plusDays(REVIEW_INTERVAL_DAYS[0]);
    }

    /** 정답이면 SRS 단계를 올려 복습 간격을 늘리고, 오답이면 0단계로 되돌린다. */
    public void applyReview(boolean correct) {
        if (correct) {
            correctCount++;
            srsStage = Math.min(srsStage + 1, MAX_STAGE);
        } else {
            wrongCount++;
            srsStage = 0;
        }
        lastStudiedAt = LocalDateTime.now();
        nextReviewAt = lastStudiedAt.plusDays(REVIEW_INTERVAL_DAYS[srsStage]);
    }
}
