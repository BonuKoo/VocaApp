package android.example.app.exception;

public class VocaBookItemNotFoundException extends RuntimeException {
    public VocaBookItemNotFoundException(Long vocaBookItemId) {
        super("존재하지 않는 단어장-단어 매핑입니다. id=" + vocaBookItemId);
    }}
