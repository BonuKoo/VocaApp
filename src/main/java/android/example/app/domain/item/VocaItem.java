package android.example.app.domain.item;

import android.example.app.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "voca_item", uniqueConstraints = {
        @UniqueConstraint(name = "uk_voca_item_word", columnNames = "word")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VocaItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String word;

    @Column(nullable = false, length = 500)
    private String meaning;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PartOfSpeech partOfSpeech;

    @Builder
    private VocaItem(String word, String meaning, PartOfSpeech partOfSpeech) {
        this.word = word;
        this.meaning = meaning;
        this.partOfSpeech = partOfSpeech;
    }

    public void changeMeaning(String meaning) {
        this.meaning = meaning;
    }
}