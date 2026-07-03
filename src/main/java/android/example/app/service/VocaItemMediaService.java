package android.example.app.service;

import android.example.app.domain.item.VocaItem;
import android.example.app.domain.media.MediaCategory;
import android.example.app.domain.media.MediaType;
import android.example.app.domain.media.VocaItemMedia;
import android.example.app.dto.response.VocaItemMediaResponseDto;
import android.example.app.exception.FileStorageException;
import android.example.app.exception.InvalidFileException;
import android.example.app.exception.VocaItemMediaNotFoundException;
import android.example.app.domain.account.AccountRole;
import android.example.app.exception.VocaItemNotFoundException;
import android.example.app.file.FileStore;
import android.example.app.file.MediaSignatureValidator;
import android.example.app.repository.VocaItemMediaRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VocaItemMediaService {

    private final VocaItemRepository vocaItemRepository;
    private final VocaItemMediaRepository vocaItemMediaRepository;
    private final FileStore fileStore;

    @Value("${file.allowed-video-types}")
    private String allowedVideoTypesRaw;

    @Value("${file.allowed-audio-types}")
    private String allowedAudioTypesRaw;

    @Value("${file.allowed-image-types}")
    private String allowedImageTypesRaw;

    @Value("${file.max-video-size}")
    private long maxVideoSize;

    @Value("${file.max-audio-size}")
    private long maxAudioSize;

    @Value("${file.max-image-size}")
    private long maxImageSize;

    /** 같은 (VocaItem, MediaCategory, MediaType) 슬롯이 있으면 파일 교체, 없으면 신규 생성. 콘텐츠 관리 역할만 가능. */
    @Transactional
    public VocaItemMediaResponseDto upload(Long vocaItemId, MediaCategory mediaCategory, MediaType mediaType, MultipartFile file) {
        SecurityUtil.verifyRole(AccountRole.TEACHER, AccountRole.ADMIN);
        validate(file, mediaType);
        VocaItem vocaItem = vocaItemRepository.findById(vocaItemId)
                .orElseThrow(() -> new VocaItemNotFoundException(vocaItemId));

        Optional<VocaItemMedia> existing = vocaItemMediaRepository
                .findByVocaItem_IdAndMediaCategoryAndMediaType(vocaItemId, mediaCategory, mediaType);
        String filePath = storeOnDisk(file, mediaType);

        if (existing.isPresent()) {
            VocaItemMedia media = existing.get();
            fileStore.delete(media.getFilePath());
            media.replaceFile(file.getOriginalFilename(), extractStoreFileName(filePath), filePath, file.getContentType(), file.getSize());
            return new VocaItemMediaResponseDto(media);
        }

        VocaItemMedia media = VocaItemMedia.builder()
                .vocaItem(vocaItem)
                .mediaCategory(mediaCategory)
                .mediaType(mediaType)
                .uploadFileName(file.getOriginalFilename())
                .storeFileName(extractStoreFileName(filePath))
                .filePath(filePath)
                .fileType(file.getContentType())
                .fileSize(file.getSize())
                .build();

        return new VocaItemMediaResponseDto(vocaItemMediaRepository.save(media));
    }

    @Transactional(readOnly = true)
    public List<VocaItemMediaResponseDto> getMediaList(Long vocaItemId) {
        if (!vocaItemRepository.existsById(vocaItemId)) {
            throw new VocaItemNotFoundException(vocaItemId);
        }
        return vocaItemMediaRepository.findAllByVocaItem_Id(vocaItemId).stream()
                .map(VocaItemMediaResponseDto::new)
                .toList();
    }

    /** 스트리밍 재생용 엔티티 조회 (파일 경로/타입이 필요해 DTO 대신 엔티티 반환) */
    @Transactional(readOnly = true)
    public VocaItemMedia getMediaEntity(Long mediaId) {
        return vocaItemMediaRepository.findById(mediaId)
                .orElseThrow(() -> new VocaItemMediaNotFoundException(mediaId));
    }

    @Transactional
    public void deleteMedia(Long vocaItemId, MediaCategory mediaCategory, MediaType mediaType) {
        SecurityUtil.verifyRole(AccountRole.TEACHER, AccountRole.ADMIN);
        VocaItemMedia media = vocaItemMediaRepository
                .findByVocaItem_IdAndMediaCategoryAndMediaType(vocaItemId, mediaCategory, mediaType)
                .orElseThrow(() -> new VocaItemMediaNotFoundException(vocaItemId));
        fileStore.delete(media.getFilePath());
        vocaItemMediaRepository.delete(media);
    }

    private String storeOnDisk(MultipartFile file, MediaType mediaType) {
        try {
            return fileStore.store(file, mediaType.name().toLowerCase());
        } catch (IOException e) {
            throw new FileStorageException("파일 저장에 실패했습니다.", e);
        }
    }

    private String extractStoreFileName(String filePath) {
        return filePath.substring(Math.max(filePath.lastIndexOf('/'), filePath.lastIndexOf('\\')) + 1);
    }

    private void validate(MultipartFile file, MediaType mediaType) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("업로드할 파일이 비어 있습니다.");
        }
        long maxSize = maxSizeFor(mediaType);
        if (file.getSize() > maxSize) {
            throw new InvalidFileException("파일 크기가 허용 한도를 초과했습니다. mediaType=" + mediaType + ", max=" + maxSize + "byte");
        }
        List<String> allowedTypes = Arrays.asList(allowedTypesFor(mediaType).split(","));
        if (!allowedTypes.contains(file.getContentType())) {
            throw new InvalidFileException("허용되지 않는 파일 형식입니다. mediaType=" + mediaType + ", type=" + file.getContentType());
        }
        if (!hasValidSignature(file, mediaType)) {
            throw new InvalidFileException("파일 내용이 선언된 형식과 일치하지 않습니다. mediaType=" + mediaType);
        }
    }

    private String allowedTypesFor(MediaType mediaType) {
        return switch (mediaType) {
            case VIDEO -> allowedVideoTypesRaw;
            case AUDIO -> allowedAudioTypesRaw;
            case IMAGE -> allowedImageTypesRaw;
        };
    }

    private long maxSizeFor(MediaType mediaType) {
        return switch (mediaType) {
            case VIDEO -> maxVideoSize;
            case AUDIO -> maxAudioSize;
            case IMAGE -> maxImageSize;
        };
    }

    // Content-Type 헤더는 클라이언트가 임의로 지정할 수 있으므로, 실제 파일 앞부분의
    // 매직 넘버를 확인해 선언된 형식과 실제 내용이 일치하는지 한 번 더 검증한다.
    private boolean hasValidSignature(MultipartFile file, MediaType mediaType) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = new byte[16];
            int read = in.read(header);
            if (read <= 0) {
                return false;
            }
            if (read < header.length) {
                header = Arrays.copyOf(header, read);
            }
            return MediaSignatureValidator.matches(mediaType, header);
        } catch (IOException e) {
            throw new FileStorageException("파일을 읽는 중 오류가 발생했습니다.", e);
        }
    }
}
