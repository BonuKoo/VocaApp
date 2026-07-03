package android.example.app.exception;

public class QuizNotFoundException extends RuntimeException {
    public QuizNotFoundException(Long id) {
        super("존재하지 않는 퀴즈입니다. id=" + id);
    }
}
