package android.example.app.exception;

public class VocaBookInUseException extends RuntimeException {
    public VocaBookInUseException(Long vocaBookId) {
        super("등록된 단어가 존재하는 단어장은 삭제할 수 없습니다. id=" + vocaBookId);
    }}
