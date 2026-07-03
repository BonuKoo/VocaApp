package android.example.app.dto.response;

import android.example.app.domain.media.VocaItemMedia;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class VocaItemMediaResponseDto {
    private final Long id;
    private final Long vocaItemId;
    private final String mediaCategory;
    private final String mediaCategoryDescription;
    private final String mediaType;
    private final String uploadFileName;
    private final String fileType;
    private final long fileSize;
    private final LocalDateTime updatedAt;

    public VocaItemMediaResponseDto(VocaItemMedia media) {
        this.id = media.getId();
        this.vocaItemId = media.getVocaItem().getId();
        this.mediaCategory = media.getMediaCategory().name();
        this.mediaCategoryDescription = media.getMediaCategory().getDescription();
        this.mediaType = media.getMediaType().name();
        this.uploadFileName = media.getUploadFileName();
        this.fileType = media.getFileType();
        this.fileSize = media.getFileSize();
        this.updatedAt = media.getUpdatedAt();
    }
}
