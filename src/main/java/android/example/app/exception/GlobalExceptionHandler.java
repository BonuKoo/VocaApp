package android.example.app.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAccountNotFound(AccountNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail(DuplicateEmailException e) {
        return toResponse(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(VocaItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVocaItemNotFound(VocaItemNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(VocaBookNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVocaBookNotFound(VocaBookNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(DuplicateVocaItemException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateVocaItem(DuplicateVocaItemException e) {
        return toResponse(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("잘못된 요청입니다.");
        return toResponse(message, HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<ErrorResponse> toResponse(String message, HttpStatus status) {
        ErrorResponse body = ErrorResponse.builder()
                .message(message)
                .status(status.value())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(status).body(body);
    }
    @ExceptionHandler(VocaItemInUseException.class)
    public ResponseEntity<ErrorResponse> handleVocaItemInUse(VocaItemInUseException e) {
        return toResponse(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(VocaBookInUseException.class)
    public ResponseEntity<ErrorResponse> handleVocaBookInUse(VocaBookInUseException e) {
        return toResponse(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(VocaBookItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVocaBookItemNotFound(VocaBookItemNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(VocaItemMediaNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVocaItemMediaNotFound(VocaItemMediaNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<ErrorResponse> handleInvalidFile(InvalidFileException e) {
        return toResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(QuizNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleQuizNotFound(QuizNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(InsufficientQuizItemsException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientQuizItems(InsufficientQuizItemsException e) {
        return toResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InvalidQuizAnswerException.class)
    public ResponseEntity<ErrorResponse> handleInvalidQuizAnswer(InvalidQuizAnswerException e) {
        return toResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(WrongAnswerNoteNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleWrongAnswerNoteNotFound(WrongAnswerNoteNotFoundException e) {
        return toResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ErrorResponse> handleFileStorage(FileStorageException e) {
        return toResponse("파일 처리 중 오류가 발생했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(InvalidQuizRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidQuizRequest(InvalidQuizRequestException e) {
        return toResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccountInUseException.class)
    public ResponseEntity<ErrorResponse> handleAccountInUse(AccountInUseException e) {
        return toResponse(e.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException e) {
        return toResponse(e.getMessage(), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(InvalidBulkDataRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBulkDataRequest(InvalidBulkDataRequestException e) {
        return toResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<ErrorResponse> handleForbiddenOperation(ForbiddenOperationException e) {
        return toResponse(e.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRefreshToken(InvalidRefreshTokenException e) {
        return toResponse(e.getMessage(), HttpStatus.UNAUTHORIZED);
    }
}
