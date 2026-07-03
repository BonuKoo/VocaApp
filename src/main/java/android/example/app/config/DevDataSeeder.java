package android.example.app.config;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.media.MediaCategory;
import android.example.app.domain.media.MediaType;
import android.example.app.domain.media.VocaItemMedia;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemMediaRepository;
import android.example.app.repository.VocaItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

/**
 * 로컬 개발 환경에서 프론트(정적 데모 페이지/Android 앱) 연동 확인용 더미 데이터를 채운다.
 * 계정/단어/단어장/단어장-단어 연결/미디어를 각각 없을 때만 생성하는 방식이라,
 * 이미 수동으로 만들어둔 개발 DB 데이터를 건드리지 않고 부족한 부분만 보충하며,
 * 재기동해도 중복 생성되지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DevDataSeeder implements ApplicationRunner {

    private final AccountRepository accountRepository;
    private final VocaBookRepository vocaBookRepository;
    private final VocaItemRepository vocaItemRepository;
    private final VocaBookItemRepository vocaBookItemRepository;
    private final VocaItemMediaRepository vocaItemMediaRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${file.base-dir}")
    private String baseDir;

    @Value("${app.seed-dummy-data:false}")
    private boolean seedEnabled;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        Account teacher = findOrCreateAccount("teacher@example.com", "1234", "김선생", AccountRole.TEACHER);
        Account student = findOrCreateAccount("student@example.com", "1234", "박학생", AccountRole.STUDENT);
        // Bulk 더미 생성 등 ADMIN 전용 기능 확인용
        findOrCreateAccount("admin@example.com", "1234", "관리자", AccountRole.ADMIN);

        VocaItem apple = findOrCreateItem("apple", "사과", PartOfSpeech.NOUN);
        VocaItem run = findOrCreateItem("run", "달리다", PartOfSpeech.VERB);
        VocaItem happy = findOrCreateItem("happy", "행복한", PartOfSpeech.ADJECTIVE);
        VocaItem quickly = findOrCreateItem("quickly", "빠르게", PartOfSpeech.ADVERB);
        VocaItem resilience = findOrCreateItem("resilience", "회복력, 탄력성", PartOfSpeech.NOUN);
        List<VocaItem> allItems = List.of(apple, run, happy, quickly, resilience);

        VocaBook defaultBook = findOrCreateBook(BookType.DEFAULT, "중학 필수 영단어", teacher);
        VocaBook customBook = findOrCreateBook(BookType.CUSTOM, "박학생의 오답 단어장", student);

        allItems.forEach(item -> linkIfAbsent(defaultBook, item));
        linkIfAbsent(customBook, apple);
        linkIfAbsent(customBook, resilience);

        seedMediaIfAbsent(apple);
        seedMediaIfAbsent(resilience);

        log.info("더미 데이터 확인/보충 완료: 계정 {}개, 단어 {}개, 단어장 {}개",
                accountRepository.count(), vocaItemRepository.count(), vocaBookRepository.count());
    }

    private Account findOrCreateAccount(String email, String password, String name, AccountRole role) {
        Account account = accountRepository.findByEmail(email)
                .orElseGet(() -> accountRepository.save(Account.builder()
                        .email(email).password(passwordEncoder.encode(password)).name(name).role(role).build()));
        // 시큐리티 도입 이전에 평문으로 시딩된 기존 개발 DB 계정을 BCrypt로 마이그레이션한다
        if (!account.getPassword().startsWith("$2")) {
            account.changePassword(passwordEncoder.encode(password));
        }
        return account;
    }

    private VocaItem findOrCreateItem(String word, String meaning, PartOfSpeech partOfSpeech) {
        return vocaItemRepository.findByWord(word)
                .orElseGet(() -> vocaItemRepository.save(VocaItem.builder()
                        .word(word).meaning(meaning).partOfSpeech(partOfSpeech).build()));
    }

    private VocaBook findOrCreateBook(BookType bookType, String title, Account creator) {
        return vocaBookRepository.findFirstByBookType(bookType)
                .orElseGet(() -> vocaBookRepository.save(VocaBook.builder()
                        .title(title).bookType(bookType).creator(creator).build()));
    }

    private void linkIfAbsent(VocaBook book, VocaItem item) {
        if (!vocaBookItemRepository.existsByVocaBook_IdAndVocaItem_Id(book.getId(), item.getId())) {
            vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(book).vocaItem(item).build());
        }
    }

    /** 실제 인코딩된 영상 대신, 스트리밍/재생 연동 확인용 더미 바이트를 파일로 저장하고 미디어 레코드를 만든다. */
    private void seedMediaIfAbsent(VocaItem item) {
        boolean exists = vocaItemMediaRepository
                .findByVocaItem_IdAndMediaCategoryAndMediaType(item.getId(), MediaCategory.PRONUNCIATION, MediaType.VIDEO)
                .isPresent();
        if (exists) {
            return;
        }
        try {
            String storeFileName = UUID.randomUUID() + ".mp4";
            Path targetDir = Paths.get(baseDir, MediaType.VIDEO.name().toLowerCase()).toAbsolutePath().normalize();
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(storeFileName);
            byte[] dummyContent = ("dummy-video-for-" + item.getWord()).getBytes(StandardCharsets.UTF_8);
            Files.write(targetFile, dummyContent);

            VocaItemMedia media = VocaItemMedia.builder()
                    .vocaItem(item)
                    .mediaCategory(MediaCategory.PRONUNCIATION)
                    .mediaType(MediaType.VIDEO)
                    .uploadFileName(item.getWord() + "-pronounce.mp4")
                    .storeFileName(storeFileName)
                    .filePath(targetFile.toString())
                    .fileType("video/mp4")
                    .fileSize(dummyContent.length)
                    .build();
            vocaItemMediaRepository.save(media);
        } catch (IOException e) {
            log.warn("더미 미디어 파일 생성 실패: word={}", item.getWord(), e);
        }
    }
}
