package android.example.app.controller;

import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.media.MediaCategory;
import android.example.app.domain.media.MediaType;
import android.example.app.repository.VocaItemMediaRepository;
import android.example.app.repository.VocaItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "TEACHER") // 미디어 업로드/삭제는 TEACHER/ADMIN 전용
class VocaItemMediaControllerTest {

    // 실제 형식 검증(매직 넘버 확인)을 통과시키기 위한 최소한의 컨테이너 헤더
    private static final byte[] MP4_MAGIC = {0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
    private static final byte[] MP3_MAGIC = {'I', 'D', '3', 3, 0, 0, 0, 0, 0, 0};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    @Autowired
    MockMvc mockMvc;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    VocaItemMediaRepository vocaItemMediaRepository;

    VocaItem vocaItem;

    @BeforeEach
    void setUp() {
        vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple").meaning("사과").partOfSpeech(PartOfSpeech.NOUN).build());
    }

    private MockMultipartFile mediaFile(String filename, String contentType, byte[] content) {
        return new MockMultipartFile("file", filename, contentType, content);
    }

    @Test
    @WithMockUser
    void 일반_사용자가_업로드하면_403() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PUT,
                        "/api/voca-items/{id}/media/PRONUNCIATION/VIDEO", vocaItem.getId())
                        .file(mediaFile("a.mp4", "video/mp4", videoBytes("x"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void 일반_사용자가_삭제하면_403() throws Exception {
        mockMvc.perform(delete("/api/voca-items/{id}/media/PRONUNCIATION/VIDEO", vocaItem.getId()))
                .andExpect(status().isForbidden());
    }

    private byte[] videoBytes(String suffix) {
        return concat(MP4_MAGIC, suffix.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] audioBytes(String suffix) {
        return concat(MP3_MAGIC, suffix.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] imageBytes(int totalSize) {
        byte[] content = new byte[totalSize];
        System.arraycopy(PNG_MAGIC, 0, content, 0, PNG_MAGIC.length);
        return content;
    }

    private byte[] concat(byte[] a, byte[] b) {
        byte[] result = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return result;
    }

    @Test
    void 영상_업로드_성공() throws Exception {
        MockMultipartFile file = mediaFile("pronounce.mp4", "video/mp4", videoBytes("video-bytes"));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vocaItemId").value(vocaItem.getId()))
                .andExpect(jsonPath("$.mediaCategory").value("PRONUNCIATION"))
                .andExpect(jsonPath("$.mediaType").value("VIDEO"))
                .andExpect(jsonPath("$.uploadFileName").value("pronounce.mp4"));
    }

    @Test
    void 같은_슬롯_재업로드시_교체() throws Exception {
        MockMultipartFile first = mediaFile("first.mp4", "video/mp4", videoBytes("first-bytes"));
        String firstResponse = mockMvc.perform(multipart(HttpMethod.PUT,
                        "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(first))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long firstId = Long.valueOf(com.jayway.jsonpath.JsonPath.read(firstResponse, "$.id").toString());

        MockMultipartFile second = mediaFile("second.mp4", "video/mp4", videoBytes("second-bytes"));
        mockMvc.perform(multipart(HttpMethod.PUT,
                        "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.uploadFileName").value("second.mp4"));

        mockMvc.perform(get("/api/voca-items/{vocaItemId}/media", vocaItem.getId()))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 같은_단어라도_형식이_다르면_별도_슬롯으로_저장() throws Exception {
        MockMultipartFile videoFile = mediaFile("pronounce.mp4", "video/mp4", videoBytes("video-bytes"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(videoFile))
                .andExpect(status().isOk());

        MockMultipartFile audioFile = mediaFile("pronounce.mp3", "audio/mpeg", audioBytes("audio-bytes"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.AUDIO)
                        .file(audioFile))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/voca-items/{vocaItemId}/media", vocaItem.getId()))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void 허용되지_않는_형식이면_400() throws Exception {
        MockMultipartFile file = mediaFile("doc.txt", "text/plain", "not-a-video".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 선언된_형식과_실제_내용이_다르면_400() throws Exception {
        // Content-Type은 video/mp4라고 주장하지만 실제 바이트는 mp4 매직 넘버가 아님
        MockMultipartFile file = mediaFile("fake.mp4", "video/mp4", "this-is-not-really-an-mp4-file".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 허용_용량을_초과하면_400() throws Exception {
        // file.max-image-size(5MB)를 넘는 이미지는 매직 넘버가 유효해도 거부돼야 한다
        MockMultipartFile file = mediaFile("big.png", "image/png", imageBytes(5 * 1024 * 1024 + 1));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.IMAGE)
                        .file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 존재하지_않는_단어면_404() throws Exception {
        MockMultipartFile file = mediaFile("pronounce.mp4", "video/mp4", videoBytes("bytes"));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        999999L, MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isNotFound());
    }

    @Test
    void 영상_삭제_성공() throws Exception {
        MockMultipartFile file = mediaFile("pronounce.mp4", "video/mp4", videoBytes("bytes"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/voca-items/{vocaItemId}/media", vocaItem.getId()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 영상_스트리밍_Range요청_206() throws Exception {
        byte[] content = videoBytes("0123456789abcdefghij");
        MockMultipartFile file = mediaFile("pronounce.mp4", "video/mp4", content);

        String uploadResponse = mockMvc.perform(multipart(HttpMethod.PUT,
                        "/api/voca-items/{vocaItemId}/media/{mediaCategory}/{mediaType}",
                        vocaItem.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                        .file(file))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String mediaId = com.jayway.jsonpath.JsonPath.read(uploadResponse, "$.id").toString();

        mockMvc.perform(get("/api/media/{mediaId}/stream", mediaId)
                        .header("Range", "bytes=0-9"))
                .andExpect(status().isPartialContent())
                .andExpect(header().exists("Content-Range"));
    }
}
