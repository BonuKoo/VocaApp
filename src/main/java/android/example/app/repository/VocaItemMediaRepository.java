package android.example.app.repository;

import android.example.app.domain.media.MediaCategory;
import android.example.app.domain.media.MediaType;
import android.example.app.domain.media.VocaItemMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VocaItemMediaRepository extends JpaRepository<VocaItemMedia, Long> {
    Optional<VocaItemMedia> findByVocaItem_IdAndMediaCategoryAndMediaType(Long vocaItemId, MediaCategory mediaCategory, MediaType mediaType);
    List<VocaItemMedia> findAllByVocaItem_Id(Long vocaItemId);
}
