package android.example.app.exception;

public class VocaItemMediaNotFoundException extends RuntimeException {
    public VocaItemMediaNotFoundException(Long id) {
        super("존재하지 않는 미디어입니다. id=" + id);
    }
}
