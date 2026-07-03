package android.example.app.exception;

public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException() {
        super("다른 계정의 리소스에 접근할 수 없습니다.");
    }

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
