package android.example.app.service;

import android.example.app.domain.wrongnote.WrongAnswerNote;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.WrongAnswerNoteResponseDto;
import android.example.app.exception.AccountNotFoundException;
import android.example.app.exception.WrongAnswerNoteNotFoundException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WrongAnswerNoteService {

    private final AccountRepository accountRepository;
    private final WrongAnswerNoteRepository wrongAnswerNoteRepository;

    @Transactional(readOnly = true)
    public PageResponseDto<WrongAnswerNoteResponseDto> getNotes(Long accountId, Pageable pageable) {
        SecurityUtil.verifyAccountAccess(accountId);
        if (!accountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        Page<WrongAnswerNote> page =
                wrongAnswerNoteRepository.findAllByAccount_IdOrderByLastWrongAtDesc(accountId, pageable);
        return new PageResponseDto<>(page, WrongAnswerNoteResponseDto::new);
    }

    /** 학습자가 해당 단어를 극복했다고 판단하면 오답노트에서 제거한다. 노트 소유자(또는 ADMIN)만 가능. */
    @Transactional
    public void resolveNote(Long noteId) {
        WrongAnswerNote note = wrongAnswerNoteRepository.findById(noteId)
                .orElseThrow(() -> new WrongAnswerNoteNotFoundException(noteId));
        SecurityUtil.verifyAccountAccess(note.getAccount().getId());
        wrongAnswerNoteRepository.delete(note);
    }
}
