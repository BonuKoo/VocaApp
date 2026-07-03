package android.example.app.exception;

public class VocaBookNotFoundException extends RuntimeException {
    public VocaBookNotFoundException(Long id) {
        super("존재하지 않는 단어장입니다. id=" + id);
    }}
