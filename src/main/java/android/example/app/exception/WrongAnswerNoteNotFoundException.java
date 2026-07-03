package android.example.app.exception;

public class WrongAnswerNoteNotFoundException extends RuntimeException {
    public WrongAnswerNoteNotFoundException(Long id) {
        super("존재하지 않는 오답노트 항목입니다. id=" + id);
    }
}
