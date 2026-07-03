package android.example.app.domain.bookitem;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.item.VocaItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "voca_book_item", uniqueConstraints = {
        @UniqueConstraint(name = "uk_book_item", columnNames = {"voca_book_id", "voca_item_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VocaBookItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_book_id", nullable = false)
    private VocaBook vocaBook;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_item_id", nullable = false)
    private VocaItem vocaItem;

    @Builder
    private VocaBookItem(VocaBook vocaBook, VocaItem vocaItem) {
        this.vocaBook = vocaBook;
        this.vocaItem = vocaItem;
    }
}