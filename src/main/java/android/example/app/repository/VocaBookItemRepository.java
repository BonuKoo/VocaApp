package android.example.app.repository;

import android.example.app.domain.bookitem.VocaBookItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VocaBookItemRepository extends JpaRepository<VocaBookItem, Long> {

    boolean existsByVocaBook_IdAndVocaItem_Id(Long vocaBookId, Long vocaItemId);

    @Query("select vbi from VocaBookItem vbi " +
            "join fetch vbi.vocaItem " +
            "where vbi.vocaBook.id = :vocaBookId order by vbi.id asc")
    List<VocaBookItem> findAllByVocaBookIdWithVocaItem(@Param("vocaBookId") Long vocaBookId);

    boolean existsByVocaItem_Id(Long vocaItemId);       // VocaItem 삭제 가능 여부 체크
    boolean existsByVocaBook_Id(Long vocaBookId);        // VocaBook 삭제 가능 여부 체크
    Optional<VocaBookItem> findByIdAndVocaBook_Id(Long id, Long vocaBookId); // 소속 검증 후 삭제

}