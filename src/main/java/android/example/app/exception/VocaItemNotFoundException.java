package android.example.app.exception;

public class VocaItemNotFoundException extends RuntimeException {
    public VocaItemNotFoundException(Long id) {
        super("존재하지 않는 단어입니다. id=" + id);
    }}
