package android.example.app.exception;

public class InvalidQuizRequestException extends RuntimeException {
    public InvalidQuizRequestException(String message) {
        super(message);
    }
}
