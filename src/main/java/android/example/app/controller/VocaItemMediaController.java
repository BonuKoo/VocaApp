package android.example.app.controller;

import android.example.app.domain.media.MediaCategory;
import android.example.app.domain.media.MediaType;
import android.example.app.domain.media.VocaItemMedia;
import android.example.app.dto.response.VocaItemMediaResponseDto;
import android.example.app.exception.FileStorageException;
import android.example.app.service.VocaItemMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class VocaItemMediaController {

    private final VocaItemMediaService vocaItemMediaService;

    @PutMapping(value = "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}", consumes = "multipart/form-data")
    public ResponseEntity<VocaItemMediaResponseDto> upload(
            @PathVariable Long vocaItemId,
            @PathVariable MediaCategory mediaCategory,
            @PathVariable MediaType mediaType,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(vocaItemMediaService.upload(vocaItemId, mediaCategory, mediaType, file));
    }

    @GetMapping("/api/voca-items/{vocaItemId}/media")
    public ResponseEntity<List<VocaItemMediaResponseDto>> getMediaList(@PathVariable Long vocaItemId) {
        return ResponseEntity.ok(vocaItemMediaService.getMediaList(vocaItemId));
    }

    @DeleteMapping("/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}")
    public ResponseEntity<Void> deleteMedia(
            @PathVariable Long vocaItemId,
            @PathVariable MediaCategory mediaCategory,
            @PathVariable MediaType mediaType
    ) {
        vocaItemMediaService.deleteMedia(vocaItemId, mediaCategory, mediaType);
        return ResponseEntity.noContent().build();
    }

    /** Range 헤더를 해석해 파일 일부 구간만 응답 -> 영상/오디오 탐색(seek) 지원 */
    @GetMapping("/api/media/{mediaId}/stream")
    public ResponseEntity<ResourceRegion> stream(
            @PathVariable Long mediaId,
            @RequestHeader HttpHeaders headers
    ) throws IOException {
        VocaItemMedia media = vocaItemMediaService.getMediaEntity(mediaId);

        UrlResource resource;
        try {
            resource = new UrlResource("file:" + media.getFilePath());
        } catch (MalformedURLException e) {
            throw new FileStorageException("파일 경로가 올바르지 않습니다.", e);
        }

        ResourceRegion region = resolveRegion(resource, headers);
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .contentType(MediaTypeFactory.getMediaType(resource).orElse(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM))
                .body(region);
    }

    private ResourceRegion resolveRegion(UrlResource resource, HttpHeaders headers) throws IOException {
        long contentLength = resource.contentLength();
        List<HttpRange> ranges = headers.getRange();
        if (ranges.isEmpty()) {
            long rangeLength = Math.min(1_000_000, contentLength);
            return new ResourceRegion(resource, 0, rangeLength);
        }
        HttpRange range = ranges.get(0);
        long start = range.getRangeStart(contentLength);
        long end = range.getRangeEnd(contentLength);
        long rangeLength = Math.min(1_000_000, end - start + 1);
        return new ResourceRegion(resource, start, rangeLength);
    }
}
