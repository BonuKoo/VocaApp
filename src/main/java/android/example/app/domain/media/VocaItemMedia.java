package android.example.app.domain.media;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.item.VocaItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "voca_item_media", uniqueConstraints = {
        @UniqueConstraint(name = "uk_item_media_slot", columnNames = {"voca_item_id", "media_category", "media_type"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VocaItemMedia extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_item_id", nullable = false)
    private VocaItem vocaItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_category", nullable = false, length = 20)
    private MediaCategory mediaCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 20)
    private MediaType mediaType;

    @Column(nullable = false, length = 255)
    private String uploadFileName; // 사용자가 업로드한 원본 파일명

    @Column(nullable = false, unique = true, length = 100)
    private String storeFileName;  // UUID 기반 서버 저장 파일명

    @Column(nullable = false, length = 500)
    private String filePath;

    @Column(nullable = false, length = 100)
    private String fileType;       // MIME type

    @Column(nullable = false)
    private long fileSize;

    @Builder
    private VocaItemMedia(VocaItem vocaItem, MediaCategory mediaCategory, MediaType mediaType, String uploadFileName,
                          String storeFileName, String filePath, String fileType, long fileSize) {
        this.vocaItem = vocaItem;
        this.mediaCategory = mediaCategory;
        this.mediaType = mediaType;
        this.uploadFileName = uploadFileName;
        this.storeFileName = storeFileName;
        this.filePath = filePath;
        this.fileType = fileType;
        this.fileSize = fileSize;
    }

    public void replaceFile(String uploadFileName, String storeFileName, String filePath, String fileType, long fileSize) {
        this.uploadFileName = uploadFileName;
        this.storeFileName = storeFileName;
        this.filePath = filePath;
        this.fileType = fileType;
        this.fileSize = fileSize;
    }
}
