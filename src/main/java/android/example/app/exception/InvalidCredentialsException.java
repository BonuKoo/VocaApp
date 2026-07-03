package android.example.app.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        // 이메일 존재 여부가 드러나지 않도록 단일 메시지를 사용한다
        super("이메일 또는 비밀번호가 올바르지 않습니다.");
    }
}
