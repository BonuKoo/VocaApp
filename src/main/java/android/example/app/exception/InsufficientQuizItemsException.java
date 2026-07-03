package android.example.app.exception;

public class InsufficientQuizItemsException extends RuntimeException {
    public InsufficientQuizItemsException(int required, int actual) {
        super("퀴즈를 만들기에 단어 수가 부족합니다. 최소 " + required + "개 필요, 현재 " + actual + "개");
    }
}
