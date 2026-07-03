package android.example.app.service;


import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.dto.request.VocaBookCreateRequestDto;
import android.example.app.dto.request.VocaBookUpdateRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.VocaBookResponseDto;
import android.example.app.exception.AccountNotFoundException;
import android.example.app.exception.VocaBookInUseException;
import android.example.app.exception.VocaBookNotFoundException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VocaBookService {

    private final VocaBookRepository vocaBookRepository;
    private final AccountRepository accountRepository;
    private final VocaBookItemRepository vocaBookItemRepository;

    @Transactional
    public VocaBookResponseDto createBook(VocaBookCreateRequestDto requestDto) {
        // 시스템 기본 제공(DEFAULT) 단어장은 콘텐츠 관리 권한이 있는 역할만 만들 수 있다
        if (requestDto.getBookType() == BookType.DEFAULT) {
            SecurityUtil.verifyRole(AccountRole.TEACHER, AccountRole.ADMIN);
        }
        Account creator = accountRepository.findById(requestDto.getCreatorId())
                .orElseThrow(() -> new AccountNotFoundException(requestDto.getCreatorId()));

        VocaBook vocaBook = VocaBook.builder()
                .title(requestDto.getTitle())
                .bookType(requestDto.getBookType())
                .creator(creator)
                .build();

        return new VocaBookResponseDto(vocaBookRepository.save(vocaBook));
    }

    @Transactional(readOnly = true)
    public VocaBookResponseDto getBook(Long vocaBookId) {
        return new VocaBookResponseDto(findBookOrThrow(vocaBookId));
    }

    private VocaBook findBookOrThrow(Long vocaBookId) {
        return vocaBookRepository.findById(vocaBookId)
                .orElseThrow(() -> new VocaBookNotFoundException(vocaBookId));
    }


    /** 단어장 제목을 변경한다. 생성자(또는 ADMIN)만 가능. */
    @Transactional
    public VocaBookResponseDto updateBook(Long vocaBookId, VocaBookUpdateRequestDto requestDto) {
        VocaBook vocaBook = findBookOrThrow(vocaBookId);
        SecurityUtil.verifyAccountAccess(vocaBook.getCreator().getId());
        vocaBook.changeTitle(requestDto.getTitle());
        return new VocaBookResponseDto(vocaBook);
    }

    /** 단어장을 삭제한다. 생성자(또는 ADMIN)만 가능. */
    @Transactional
    public void deleteBook(Long vocaBookId) {
        VocaBook vocaBook = findBookOrThrow(vocaBookId);
        SecurityUtil.verifyAccountAccess(vocaBook.getCreator().getId());
        if (vocaBookItemRepository.existsByVocaBook_Id(vocaBookId)) {
            throw new VocaBookInUseException(vocaBookId);
        }
        vocaBookRepository.delete(vocaBook);
    }

    @Transactional(readOnly = true)
    public PageResponseDto<VocaBookResponseDto> searchBooks(BookType bookType, Long creatorId, Pageable pageable) {
        Page<VocaBook> result = vocaBookRepository.search(bookType, creatorId, pageable);
        return new PageResponseDto<>(result, VocaBookResponseDto::new);
    }

}
