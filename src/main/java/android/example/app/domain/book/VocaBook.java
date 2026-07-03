package android.example.app.domain.book;


import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.account.Account;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "voca_book")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VocaBook extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookType bookType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private Account creator;

    @Builder
    private VocaBook(String title, BookType bookType, Account creator) {
        this.title = title;
        this.bookType = bookType;
        this.creator = creator;
    }

    public void changeTitle(String title) {
        this.title = title;
    }
}