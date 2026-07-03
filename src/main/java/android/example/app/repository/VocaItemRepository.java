package android.example.app.repository;

import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VocaItemRepository extends JpaRepository<VocaItem, Long> {
    Optional<VocaItem> findByWord(String word);
    boolean existsById(Long id);

    @Query("select i from VocaItem i where " +
            "(:keyword is null or i.word like %:keyword% or i.meaning like %:keyword%) " +
            "and (:partOfSpeech is null or i.partOfSpeech = :partOfSpeech)")
    Page<VocaItem> search(@Param("keyword") String keyword,
                          @Param("partOfSpeech") PartOfSpeech partOfSpeech,
                          Pageable pageable);
}
