package android.example.app.service;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.BulkDataCreateRequestDto;
import android.example.app.dto.response.BulkDataResponseDto;
import android.example.app.exception.InvalidBulkDataRequestException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 개발/테스트 환경에서 더미 계정·단어·단어장을 대량으로 생성한다.
 * app.bulk-dummy-enabled=true 일 때만 빈으로 등록된다 (운영 배포 시 flag를 끌 것).
 * 실행마다 runId(밀리초 타임스탬프의 36진수)를 이메일/단어에 넣어 유니크 제약 충돌을 피한다.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.bulk-dummy-enabled", havingValue = "true")
@RequiredArgsConstructor
public class BulkDataService {

    // 벌크 생성 계정의 공통 비밀번호 (개발용)
    private static final String BULK_ACCOUNT_PASSWORD = "bulk1234";

    private final AccountRepository accountRepository;
    private final VocaItemRepository vocaItemRepository;
    private final VocaBookRepository vocaBookRepository;
    private final VocaBookItemRepository vocaBookItemRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public BulkDataResponseDto generate(BulkDataCreateRequestDto requestDto) {
        SecurityUtil.verifyRole(AccountRole.ADMIN);
        long start = System.currentTimeMillis();
        String runId = Long.toString(start, 36);
        Random random = new Random();

        List<Account> accounts = createAccounts(requestDto.accountCountOrZero(), runId);
        List<VocaItem> items = createVocaItems(requestDto.vocaItemCountOrZero(), runId, random);
        List<VocaBook> books = createVocaBooks(requestDto.vocaBookCountOrZero(), runId, accounts, random);
        int linkedItems = linkItemsToBooks(books, items, requestDto.itemsPerBookOrDefault(), random);

        long elapsed = System.currentTimeMillis() - start;
        log.info("벌크 더미 데이터 생성 완료: 계정 {}건, 단어 {}건, 단어장 {}건, 연결 {}건 ({}ms)",
                accounts.size(), items.size(), books.size(), linkedItems, elapsed);

        return BulkDataResponseDto.builder()
                .createdAccounts(accounts.size())
                .createdVocaItems(items.size())
                .createdVocaBooks(books.size())
                .createdBookItems(linkedItems)
                .sampleAccountEmail(accounts.isEmpty() ? null : accounts.get(0).getEmail())
                .accountPassword(BULK_ACCOUNT_PASSWORD)
                .elapsedMs(elapsed)
                .build();
    }

    private List<Account> createAccounts(int count, String runId) {
        if (count == 0) {
            return List.of();
        }
        // BCrypt 인코딩은 회당 수십 ms가 걸리므로 한 번만 인코딩해 모든 계정에 재사용한다
        String encodedPassword = passwordEncoder.encode(BULK_ACCOUNT_PASSWORD);
        List<Account> accounts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            accounts.add(Account.builder()
                    .email("bulk-" + runId + "-" + i + "@example.com")
                    .password(encodedPassword)
                    .name("더미사용자" + i)
                    .role(AccountRole.STUDENT)
                    .build());
        }
        return accountRepository.saveAll(accounts);
    }

    private List<VocaItem> createVocaItems(int count, String runId, Random random) {
        if (count == 0) {
            return List.of();
        }
        PartOfSpeech[] posValues = PartOfSpeech.values();
        List<VocaItem> items = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            items.add(VocaItem.builder()
                    .word("bulk-" + runId + "-word-" + i)
                    .meaning("더미 뜻 " + i)
                    .partOfSpeech(posValues[random.nextInt(posValues.length)])
                    .build());
        }
        return vocaItemRepository.saveAll(items);
    }

    private List<VocaBook> createVocaBooks(int count, String runId, List<Account> createdAccounts, Random random) {
        if (count == 0) {
            return List.of();
        }
        // 이번 실행에서 계정을 만들지 않았다면 기존 계정 중에서 생성자를 고른다
        List<Account> creatorPool = createdAccounts.isEmpty()
                ? accountRepository.findAll(PageRequest.of(0, 100)).getContent()
                : createdAccounts;
        if (creatorPool.isEmpty()) {
            throw new InvalidBulkDataRequestException(
                    "단어장을 만들려면 계정이 필요합니다. accountCount를 함께 지정하거나 계정을 먼저 만드세요.");
        }
        List<VocaBook> books = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            books.add(VocaBook.builder()
                    .title("더미 단어장 " + runId + "-" + i)
                    .bookType(BookType.CUSTOM)
                    .creator(creatorPool.get(random.nextInt(creatorPool.size())))
                    .build());
        }
        return vocaBookRepository.saveAll(books);
    }

    private int linkItemsToBooks(List<VocaBook> books, List<VocaItem> createdItems, int itemsPerBook, Random random) {
        if (books.isEmpty() || itemsPerBook == 0) {
            return 0;
        }
        // 이번 실행에서 단어를 만들지 않았다면 기존 단어 풀에서 고른다
        List<VocaItem> itemPool = createdItems.isEmpty()
                ? vocaItemRepository.findAll(PageRequest.of(0, 1000)).getContent()
                : createdItems;
        if (itemPool.isEmpty()) {
            return 0;
        }
        List<VocaBookItem> links = new ArrayList<>();
        for (VocaBook book : books) {
            List<VocaItem> shuffled = new ArrayList<>(itemPool);
            Collections.shuffle(shuffled, random);
            int linkCount = Math.min(itemsPerBook, shuffled.size());
            for (int i = 0; i < linkCount; i++) {
                links.add(VocaBookItem.builder().vocaBook(book).vocaItem(shuffled.get(i)).build());
            }
        }
        return vocaBookItemRepository.saveAll(links).size();
    }
}
