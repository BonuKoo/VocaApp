package android.example.app.service;

import android.example.app.domain.account.Account;
import android.example.app.domain.auth.RefreshToken;
import android.example.app.dto.request.AccountCreateRequestDto;
import android.example.app.dto.request.AccountUpdateRequestDto;
import android.example.app.dto.request.LoginRequestDto;
import android.example.app.dto.response.AccountResponseDto;
import android.example.app.dto.response.LoginResponseDto;
import android.example.app.exception.AccountInUseException;
import android.example.app.exception.AccountNotFoundException;
import android.example.app.exception.DuplicateEmailException;
import android.example.app.exception.InvalidCredentialsException;
import android.example.app.exception.InvalidRefreshTokenException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.QuizAttemptRepository;
import android.example.app.repository.RefreshTokenRepository;
import android.example.app.repository.StudyRecordRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import android.example.app.security.SecurityUtil;
import android.example.app.security.jwt.TokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final VocaBookRepository vocaBookRepository;
    private final StudyRecordRepository studyRecordRepository;
    private final WrongAnswerNoteRepository wrongAnswerNoteRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    @Value("${jwt.refresh-expiry-days}")
    private long refreshExpiryDays;

    @Transactional
    public AccountResponseDto register(AccountCreateRequestDto requestDto) {
        if (accountRepository.existsByEmail(requestDto.getEmail())) {
            throw new DuplicateEmailException(requestDto.getEmail());
        }

        Account account = Account.builder()
                .email(requestDto.getEmail())
                .password(passwordEncoder.encode(requestDto.getPassword()))
                .name(requestDto.getName())
                .role(requestDto.getRole())
                .build();

        return new AccountResponseDto(accountRepository.save(account));
    }

    /** 이메일/비밀번호를 검증하고 액세스 토큰(JWT)과 리프레시 토큰을 발급한다. */
    @Transactional
    public LoginResponseDto login(LoginRequestDto requestDto) {
        Account account = accountRepository.findByEmail(requestDto.getEmail())
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(requestDto.getPassword(), account.getPassword())) {
            throw new InvalidCredentialsException();
        }
        return issueTokens(account);
    }

    /**
     * 리프레시 토큰으로 새 액세스 토큰을 발급한다.
     * 사용된 리프레시 토큰은 폐기하고 새 토큰으로 교체한다(회전) — 탈취된 토큰의 재사용을 막는다.
     */
    @Transactional
    public LoginResponseDto refresh(String refreshTokenValue) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(InvalidRefreshTokenException::new);
        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            throw new InvalidRefreshTokenException();
        }
        Account account = refreshToken.getAccount();
        refreshTokenRepository.delete(refreshToken);
        return issueTokens(account);
    }

    /** 리프레시 토큰을 폐기한다. 이미 없는 토큰이어도 조용히 성공한다(멱등). */
    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue)
                .ifPresent(refreshTokenRepository::delete);
    }

    private LoginResponseDto issueTokens(Account account) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String tokenValue = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshTokenRepository.save(RefreshToken.builder()
                .account(account)
                .token(tokenValue)
                .expiresAt(LocalDateTime.now().plusDays(refreshExpiryDays))
                .build());
        return new LoginResponseDto(account, tokenProvider.create(account), tokenValue);
    }

    @Transactional(readOnly = true)
    public AccountResponseDto getAccount(Long accountId) {
        return new AccountResponseDto(findAccountOrThrow(accountId));
    }

    /** 이름/비밀번호를 변경한다. null 또는 빈 값인 필드는 건드리지 않는다. 본인(또는 ADMIN)만 가능. */
    @Transactional
    public AccountResponseDto updateAccount(Long accountId, AccountUpdateRequestDto requestDto) {
        SecurityUtil.verifyAccountAccess(accountId);
        Account account = findAccountOrThrow(accountId);
        if (requestDto.getName() != null && !requestDto.getName().isBlank()) {
            account.changeName(requestDto.getName());
        }
        if (requestDto.getPassword() != null && !requestDto.getPassword().isBlank()) {
            account.changePassword(passwordEncoder.encode(requestDto.getPassword()));
        }
        return new AccountResponseDto(account);
    }

    /**
     * 계정을 학습 이력(학습기록/오답노트/퀴즈 응시)과 함께 삭제한다.
     * 생성한 단어장이 남아 있으면 삭제할 수 없다 (단어장을 먼저 삭제해야 한다).
     */
    @Transactional
    public void deleteAccount(Long accountId) {
        SecurityUtil.verifyAccountAccess(accountId);
        Account account = findAccountOrThrow(accountId);
        if (vocaBookRepository.existsByCreator_Id(accountId)) {
            throw new AccountInUseException(accountId);
        }
        studyRecordRepository.deleteAllByAccount_Id(accountId);
        wrongAnswerNoteRepository.deleteAllByAccount_Id(accountId);
        quizAttemptRepository.deleteAllByAccount_Id(accountId);
        refreshTokenRepository.deleteAllByAccount_Id(accountId);
        accountRepository.delete(account);
    }

    private Account findAccountOrThrow(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}
