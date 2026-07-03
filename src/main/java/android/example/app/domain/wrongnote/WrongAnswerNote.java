package android.example.app.domain.wrongnote;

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
@Table(name = "wrong_answer_note", uniqueConstraints = {
        @UniqueConstraint(name = "uk_wrong_note_account_item", columnNames = {"account_id", "voca_item_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WrongAnswerNote extends BaseTimeEntity {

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
    private int wrongCount;

    @Column(nullable = false)
    private LocalDateTime lastWrongAt;

    @Builder
    private WrongAnswerNote(Account account, VocaItem vocaItem) {
        this.account = account;
        this.vocaItem = vocaItem;
        this.wrongCount = 1;
        this.lastWrongAt = LocalDateTime.now();
    }

    public void recordWrong() {
        this.wrongCount++;
        this.lastWrongAt = LocalDateTime.now();
    }
}
