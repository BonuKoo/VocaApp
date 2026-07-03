package android.example.app.exception;

public class InvalidQuizAnswerException extends RuntimeException {
    public InvalidQuizAnswerException(String message) {
        super(message);
    }
}
